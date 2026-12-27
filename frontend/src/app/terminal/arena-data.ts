export interface Agent { id: string; name: string }
export interface Asset { id: string; name: string; ticker: string; price: number | null }
export interface Portfolio { id: string; agentId: string; balance: number }
export interface Trade {
  id: string; portfolioId: string; assetId: string; side: 'BUY' | 'SELL';
  quantity: number; price: number; totalAmount: number; realizedProfit: number; timestamp: string;
}
export interface Usage {
  model: string; inputTokens: number | null; outputTokens: number | null;
  totalTokens: number | null; latencyMs: number | null;
}
export interface Decision {
  decision: {
    id: string; agentId: string; roundId: string; action: 'BUY' | 'SELL' | 'HOLD';
    reasoning: string; confidence: number; assetId: string | null; quantity: number;
    timestamp: string; usage?: Usage | null;
  };
  status: string; tradeId: string | null; executionError: string | null;
}
export interface ArenaSnapshot {
  agents: Agent[]; assets: Asset[]; portfolios: Portfolio[]; trades: Trade[]; decisions: Decision[];
}
export interface Position {
  portfolioId: string; agentId: string; assetId: string; ticker: string;
  quantity: number; averagePrice: number; price: number | null;
  value: number | null; unrealized: number | null;
}
export interface Standing {
  agent: Agent; portfolio: Portfolio | null; positions: Position[];
  cash: number | null; equity: number | null; pnl: number | null; returnPct: number | null;
  invested: number | null; exposure: number | null; realized: number | null; unrealized: number | null;
  trades: number;
}
export const INITIAL_CASH = 1000;
export const EMPTY: ArenaSnapshot = { agents: [], assets: [], portfolios: [], trades: [], decisions: [] };
export const isNumber = (n: unknown): n is number => typeof n === 'number' && Number.isFinite(n);
export function unwrap<T>(value: T[] | { value: T[] }): T[] {
  if (Array.isArray(value)) return value;
  if (value && Array.isArray(value.value)) return value.value;
  throw new Error('Resposta da API não contém uma lista válida.');
}
export function sumKnown(values: Array<number | null>): number | null {
  return values.every(isNumber) ? values.reduce<number>((sum, v) => sum + (v ?? 0), 0) : null;
}
export const newest = <T>(items: readonly T[], timestamp: (x: T) => string): T[] =>
  [...items].sort((a, b) => Date.parse(timestamp(b)) - Date.parse(timestamp(a)));

export function calculateStandings(snapshot: ArenaSnapshot, initialCash = INITIAL_CASH): Standing[] {
  const assets = new Map(snapshot.assets.map(a => [a.id, a]));
  const trades = [...new Map(snapshot.trades.map(t => [t.id, t])).values()]
    .sort((a, b) => Date.parse(a.timestamp) - Date.parse(b.timestamp));
  return snapshot.agents.map(agent => {
    const portfolio = snapshot.portfolios.find(p => p.agentId === agent.id) ?? null;
    const ownTrades = portfolio ? trades.filter(t => t.portfolioId === portfolio.id) : [];
    const holdings = new Map<string, { quantity: number; cost: number }>();
    let consistent = true;
    for (const t of ownTrades) {
      const holding = holdings.get(t.assetId) ?? { quantity: 0, cost: 0 };
      if (!isNumber(t.quantity) || t.quantity <= 0 || !isNumber(t.price) || t.price <= 0) {
        consistent = false;
        continue;
      }
      if (t.side === 'BUY') {
        holding.quantity += t.quantity;
        holding.cost += t.quantity * t.price;
      } else if (t.side === 'SELL') {
        if (t.quantity > holding.quantity + 1e-12) consistent = false;
        const remaining = Math.max(0, holding.quantity - t.quantity);
        holding.cost = holding.quantity > 0 ? holding.cost * (remaining / holding.quantity) : 0;
        holding.quantity = remaining;
      } else {
        consistent = false;
      }
      holdings.set(t.assetId, holding);
    }
    const positions: Position[] = portfolio ? [...holdings.entries()]
      .filter(([, h]) => h.quantity > 1e-12)
      .map(([assetId, h]) => {
        const asset = assets.get(assetId);
        const price = isNumber(asset?.price) && asset.price > 0 ? asset.price : null;
        const value = price === null ? null : h.quantity * price;
        return { portfolioId: portfolio.id, agentId: agent.id, assetId,
          ticker: asset?.ticker ?? assetId.slice(0, 8), quantity: h.quantity,
          averagePrice: h.cost / h.quantity, price, value,
          unrealized: value === null ? null : value - h.cost };
      }) : [];
    const cash = isNumber(portfolio?.balance) ? portfolio.balance : null;
    const invested = consistent && portfolio ? sumKnown(positions.map(p => p.value)) : null;
    const equity = cash !== null && invested !== null ? cash + invested : null;
    const pnl = equity === null ? null : equity - initialCash;
    return { agent, portfolio, positions, cash, equity, pnl,
      returnPct: pnl === null ? null : pnl / initialCash * 100,
      invested, exposure: equity !== null && invested !== null && equity > 0 ? invested / equity * 100 : null,
      realized: consistent && portfolio ? sumKnown(ownTrades.map(t => isNumber(t.realizedProfit) ? t.realizedProfit : null)) : null,
      unrealized: consistent && portfolio ? sumKnown(positions.map(p => p.unrealized)) : null,
      trades: ownTrades.length
    };
  }).sort((a, b) => (b.equity ?? -Infinity) - (a.equity ?? -Infinity) || a.agent.name.localeCompare(b.agent.name));
}
export function lastRound(decisions: Decision[]): Decision[] {
  const sorted = newest(decisions.filter(d => d.decision.usage != null), d => d.decision.timestamp);
  const id = sorted[0]?.decision.roundId;
  return id ? sorted.filter(d => d.decision.roundId === id) : [];
}
export function agentUsage(decisions: Decision[], agentId: string) {
  const records = decisions.filter(d => d.decision.agentId === agentId && d.decision.usage != null);
  const usage = records.map(d => d.decision.usage!);
  const latency = usage.map(u => u.latencyMs).filter(isNumber);
  return { count: usage.length,
    tokens: usage.reduce((s, u) => s + (isNumber(u.totalTokens) ? u.totalTokens : 0), 0),
    knownTokenCount: usage.filter(u => isNumber(u.totalTokens)).length,
    avgLatency: latency.length ? latency.reduce((s, v) => s + v, 0) / latency.length : null };
}
export interface MarketCandle {
  openTime: string;
  closeTime: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface MarketHistory {
  assetId: string;
  ticker: string;
  interval: string;
  hours: number;
  change1h: number | null;
  change4h: number | null;
  change24h: number | null;
  totalVolume: number;
  candles: MarketCandle[];
}