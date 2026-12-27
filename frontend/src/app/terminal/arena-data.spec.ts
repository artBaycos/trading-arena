import { ArenaSnapshot, calculateStandings, lastRound, agentUsage, Decision, unwrap } from './arena-data';

function market(): ArenaSnapshot {
  return {
    agents: [{id:'a', name:'Kaori'}, {id:'b', name:'Yuki'}],
    assets: [{id:'btc',name:'Bitcoin',ticker:'BTC',price:120}],
    portfolios: [{id:'p',agentId:'a',balance:850},{id:'q',agentId:'b',balance:1000}],
    trades: [{id:'1',portfolioId:'p',assetId:'btc',side:'BUY',quantity:1,price:100,totalAmount:100,realizedProfit:0,timestamp:'2026-12-26T00:00:00Z'},
      {id:'2',portfolioId:'p',assetId:'btc',side:'BUY',quantity:1,price:150,totalAmount:150,realizedProfit:0,timestamp:'2026-12-26T01:00:00Z'},
      {id:'3',portfolioId:'p',assetId:'btc',side:'SELL',quantity:1,price:100,totalAmount:100,realizedProfit:-25,timestamp:'2026-12-26T02:00:00Z'}],
    decisions: []
  };
}
function decision(id: string, roundId: string, timestamp: string, tokens: number | null): Decision {
  return {
    decision: {id,agentId:'a',roundId,action:'HOLD',reasoning:'Preservar caixa',confidence:.6,assetId:null,quantity:0,timestamp,
      usage:{model:'test-model',inputTokens:null,outputTokens:null,totalTokens:tokens,latencyMs:400}},
    status:'HELD',tradeId:null,executionError:null
  };
}
describe('Arena data calculations', () => {
  it('sorts by mark-to-market equity', () => {
    const rows = calculateStandings(market());
    expect(rows.map(r=>r.agent.name)).toEqual(['Yuki','Kaori']);
    expect(rows[1].equity).toBeCloseTo(970, 8);
    expect(rows[1].returnPct).toBeCloseTo(-3, 8);
  });
  it('keeps weighted cost after a partial sell', () => {
    const row=calculateStandings(market()).find(r=>r.agent.id==='a')!;
    expect(row.positions[0].quantity).toBe(1);
    expect(row.positions[0].averagePrice).toBe(125);
    expect(row.realized).toBe(-25);
    expect(row.unrealized).toBe(-5);
  });
  it('makes equity unavailable when a held asset has no quote',()=>{
    const m=market(); m.assets[0].price=null;
    const rows=calculateStandings(m);
    expect(rows.find(r=>r.agent.id==='a')!.equity).toBeNull();
    expect(rows.find(r=>r.agent.id==='b')!.equity).toBe(1000);
  });
  it('does not double count a duplicate trade id',()=>{
    const m=market();m.trades.push({...m.trades[0]});
    expect(calculateStandings(m).find(r=>r.agent.id==='a')!.positions[0].quantity).toBe(1);
  });
  it('marks incomplete sell history as unknown',()=>{
    const m=market();m.trades=m.trades.slice(2);
    expect(calculateStandings(m).find(r=>r.agent.id==='a')!.equity).toBeNull();
  });
  it('unwraps both API array formats and rejects invalid responses',()=>{
    expect(unwrap([1,2])).toEqual([1,2]);
    expect(unwrap({value:[3]})).toEqual([3]);
    expect(()=>unwrap({unexpected: true} as unknown as number[])).toThrow();
  });
  it('uses the latest round with recorded model usage',()=>{
    const d1=decision('1','first','2026-12-26T00:00:00Z',100);
    const d2=decision('2','second','2026-12-26T01:00:00Z',120);
    const baseline=decision('3','baseline','2026-12-26T02:00:00Z',null);
    baseline.decision.usage=null;
    expect(lastRound([d1,d2,baseline]).map(x=>x.decision.id)).toEqual(['2']);
    expect(agentUsage([d1,d2,baseline],'a')).toEqual({count:2,tokens:220,knownTokenCount:2,avgLatency:400});
  });
  it('keeps missing token and latency metadata distinct',()=>{
    const d=decision('1','first','2026-12-26T00:00:00Z',null);
    d.decision.usage!.latencyMs=null;
    expect(agentUsage([d],'a')).toEqual({count:1,tokens:0,knownTokenCount:0,avgLatency:null});
  });
});
