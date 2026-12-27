import { CommonModule } from '@angular/common';
import { Component, computed, DestroyRef, inject, OnInit, signal, HostListener} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, exhaustMap, finalize, forkJoin, merge, of, Subject, timer } from 'rxjs';
import { ArenaApi } from './terminal/arena-api';
import { ArenaSnapshot, Asset, Decision, EMPTY, INITIAL_CASH, agentUsage, calculateStandings, isNumber, lastRound, newest, sumKnown } from './terminal/arena-data';
import { CandleChart } from './terminal/candle-chart/candle-chart';

type Tab = 'ARENA' | 'MKT' | 'RANK' | 'PORT' | 'TRD' | 'AI' | 'MEM' | 'STAT' | 'SYS';
type Sample = { time: number; price: number };
const moneyFormat = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const quantityFormat = new Intl.NumberFormat('en-US', { maximumFractionDigits: 10 });
const clockFormat = new Intl.DateTimeFormat('pt-BR', { timeZone: 'America/Sao_Paulo', hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false });
const dateFormat = new Intl.DateTimeFormat('pt-BR', { timeZone: 'America/Sao_Paulo', day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false });

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, CandleChart],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App implements OnInit {
  private readonly api = inject(ArenaApi);
  private readonly destroy = inject(DestroyRef);
  private readonly requests = new Subject<void>();
  readonly tabs: { id: Tab; label: string }[] = [
    { id: 'ARENA', label: 'Overview' }, { id: 'MKT', label: 'Market' }, { id: 'RANK', label: 'Ranking' },
    { id: 'PORT', label: 'Portfolios' }, { id: 'TRD', label: 'Trades' }, { id: 'AI', label: 'Decisions' },
    { id: 'MEM', label: 'Memory' }, { id: 'STAT', label: 'Telemetry' }, { id: 'SYS', label: 'System' }
  ];
  readonly activeTab = signal<Tab>('ARENA');
  readonly snapshot = signal<ArenaSnapshot>(EMPTY);
  readonly fetchedAt = signal<number | null>(null);
  readonly error = signal('');
  readonly loading = signal(false);
  readonly health = signal('UNKNOWN');
  readonly clock = signal(Date.now());
  readonly histories = signal<Record<string, Sample[]>>({});
  readonly chosenAsset = signal('BTC');
  readonly chosenAgent = signal('ALL');
  readonly initialCash = INITIAL_CASH;

  readonly standings = computed(() => calculateStandings(this.snapshot()));
  readonly positions = computed(() => this.standings().flatMap(r => r.positions));
  readonly trades = computed(() => newest(this.snapshot().trades, t => t.timestamp));
  readonly decisions = computed(() => newest(this.snapshot().decisions, d => d.decision.timestamp));
  readonly round = computed(() => lastRound(this.decisions()));
  readonly filteredTrades = computed(() => this.trades().filter(t => this.chosenAgent() === 'ALL' ||
    this.snapshot().portfolios.find(p => p.id === t.portfolioId)?.agentId === this.chosenAgent()));
  readonly filteredDecisions = computed(() => this.decisions().filter(d => this.chosenAgent() === 'ALL' || d.decision.agentId === this.chosenAgent()));
  readonly stats = computed(() => {
    const standings = this.standings();
    const total = (key: 'equity' | 'cash' | 'invested' | 'realized' | 'unrealized' | 'pnl') =>
      standings.length ? sumKnown(standings.map(r => r[key])) : null;
    const equity = total('equity'), invested = total('invested');
    return { equity, cash: total('cash'), invested, realized: total('realized'), unrealized: total('unrealized'),
      pnl: total('pnl'), returnPct: equity === null ? null : (equity / (standings.length * INITIAL_CASH) - 1) * 100,
      exposure: equity !== null && invested !== null && equity > 0 ? invested / equity * 100 : null };
  });
  readonly telemetry = computed(() => this.snapshot().agents.map(agent => ({
    agent, ...agentUsage(this.decisions(), agent.id),
    latest: this.round().find(d => d.decision.agentId === agent.id)?.decision.usage ?? null
  })));
  readonly roundTokens = computed(() => this.round().length ?
    sumKnown(this.round().map(d => d.decision.usage?.totalTokens ?? null)) : null);
  readonly chartAsset = computed<Asset | undefined>(() => this.snapshot().assets.find(a => a.ticker === this.chosenAsset()) ?? this.snapshot().assets[0]);
  readonly chart = computed(() => {
    const asset = this.chartAsset();
    const points = asset ? this.histories()[asset.id] ?? [] : [];
    if (!points.length) return null;
    const prices = points.map(p => p.price);
    const low = Math.min(...prices), high = Math.max(...prices);
    const padding = Math.max((high - low) * .14, high * .00015, .005);
    const min = low - padding, max = high + padding;
    const y = (price: number) => 15 + (max - price) / (max - min) * 154;
    const duration = points.at(-1)!.time - points[0].time;
    const x = (time: number) => duration > 0 ? 12 + (time - points[0].time) / duration * 448 : 12;
    return { points, min, max, line: points.map(p => `${x(p.time)},${y(p.price)}`).join(' '),
      lastX: x(points.at(-1)!.time), lastY: y(points.at(-1)!.price),
      ticks: Array.from({ length: 5 }, (_, i) => ({ value: max - i * (max - min) / 4, y: 15 + i * 38.5 })),
      start: points[0].time, end: points.at(-1)!.time, change: (points.at(-1)!.price / points[0].price - 1) * 100 };
  });
  readonly connection = computed(() => this.error() ? (this.fetchedAt() ? 'STALE' : 'OFFLINE') :
    this.fetchedAt() ? 'LIVE' : 'CONNECTING');
readonly command = signal('');
readonly commandError = signal('');
readonly showCommandHelp = signal(false);

readonly commandExamples = [
  'ARENA',
  'BTC MKT',
  'ETH MKT',
  'RANK',
  'KAORI PORT',
  'YUKI PORT',
  'SUZUKA PORT',
  'KAORI AI',
  'YUKI AI',
  'SUZUKA AI',
  'KAORI MEM',
  'YUKI MEM',
  'SUZUKA MEM',
  'TRD',
  'STAT',
  'SYS',
  'REFRESH',
  'HELP'
];

readonly commandSuggestions = computed(() => {
  const value = this.command().trim().toUpperCase();

  return this.commandExamples
    .filter(c => !value || c.startsWith(value))
    .slice(0, 6);
});

updateCommand(event: Event) {
  const input = event.target as HTMLInputElement;

  this.command.set(input.value.toUpperCase());
  this.commandError.set('');
}

executeCommand(raw = this.command()) {
  const value = raw.trim().toUpperCase();
  const parts = value.split(/\s+/);

  this.commandError.set('');
  this.showCommandHelp.set(false);

  if (!value) return;

  if (value === 'HELP') {
    this.showCommandHelp.set(true);
    this.command.set('');
    return;
  }

  if (value === 'REFRESH') {
    this.refresh();
    this.command.set('');
    return;
  }

  const tab = this.tabs.find(
    t => t.id === parts[parts.length - 1]
  );

  if (!tab || parts.length > 2) {
    this.commandError.set(
      'INVALID COMMAND — TYPE HELP'
    );
    return;
  }

  if (parts.length === 1) {
    this.openTab(tab.id);
    this.command.set('');
    return;
  }

  const target = parts[0];

  if (tab.id === 'MKT') {
    const asset = this.snapshot().assets.find(
      a => a.ticker.toUpperCase() === target
    );

    if (!asset) {
      this.commandError.set('UNKNOWN ASSET');
      return;
    }

    this.openTab('MKT');
    this.chosenAsset.set(asset.ticker);
    this.command.set('');
    return;
  }

  if (['PORT', 'AI', 'MEM', 'TRD'].includes(tab.id)) {
    const agent = this.snapshot().agents.find(
      a => a.name.toUpperCase() === target
    );

    if (!agent) {
      this.commandError.set('UNKNOWN AGENT');
      return;
    }

    this.openTab(tab.id);
    this.chosenAgent.set(agent.id);
    this.command.set('');
    return;
  }

  this.commandError.set(
    'INVALID COMMAND — TYPE HELP'
  );
}

@HostListener('window:keydown', ['$event'])
handleKeyboard(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    this.command.set('');
    this.commandError.set('');
    this.showCommandHelp.set(false);
    return;
  }

  if (event.ctrlKey && event.key.toLowerCase() === 'k') {
    event.preventDefault();

    document
      .getElementById('terminal-command')
      ?.focus();

    return;
  }

  if (event.ctrlKey || event.altKey ||
      event.metaKey || event.shiftKey) {
    return;
  }

  const match = /^F([1-9])$/.exec(event.key);

  if (match) {
    const index = Number(match[1]) - 1;
    const tab = this.tabs[index];

    if (tab) {
      event.preventDefault();
      this.openTab(tab.id);
    }
  }
}
  ngOnInit() {
    timer(0, 1000).pipe(takeUntilDestroyed(this.destroy)).subscribe(() => this.clock.set(Date.now()));
    merge(timer(0, 15000), this.requests).pipe(
      exhaustMap(() => {
        this.loading.set(true);
        return forkJoin({
          snapshot: this.api.snapshot().pipe(catchError(e => {
            this.error.set(e instanceof HttpErrorResponse ?
              `API indisponível (HTTP ${e.status || 'rede'}).` : 'Falha ao consultar a API. Verifique o backend e o proxy.');
            return of(null);
          })),
          health: this.api.health()
        }).pipe(finalize(() => this.loading.set(false)));
      }),
      takeUntilDestroyed(this.destroy)
    ).subscribe(({ snapshot, health }) => {
      this.health.set(health);
      if (!snapshot) return;
      const time = Date.now();
      this.snapshot.set(snapshot);
      this.fetchedAt.set(time);
      this.error.set('');
      this.histories.update(old => {
        const next = { ...old };
        for (const a of snapshot.assets) {
          if (isNumber(a.price) && a.price > 0) next[a.id] = [...(next[a.id] ?? []), { time, price: a.price }].slice(-240);
        }
        return next;
      });
    });
  }
  refresh() { this.requests.next(); }
  openTab(tab: Tab) { this.activeTab.set(tab); this.chosenAgent.set('ALL'); }
  selectAgent(event: Event) { this.chosenAgent.set((event.target as HTMLSelectElement).value); }
  selectAsset(event: Event) { this.chosenAsset.set((event.target as HTMLSelectElement).value); }
  viewAgent(agentId: string) { this.activeTab.set('PORT'); this.chosenAgent.set(agentId); }
  agentName(id: string) { return this.snapshot().agents.find(a => a.id === id)?.name ?? 'Unknown'; }
  tradeAgent(id: string) { return this.agentName(this.snapshot().portfolios.find(p => p.id === id)?.agentId ?? ''); }
  ticker(id: string | null) { return id ? this.snapshot().assets.find(a => a.id === id)?.ticker ?? id.slice(0, 8) : '—'; }
  agentColor(name: string) { return ({ Kaori: '#ffb545', Yuki: '#68a5ff', Suzuka: '#f677a8' } as Record<string,string>)[name] ?? '#b8c9d5'; }
  sessionChange(asset: Asset) {
    const prices = this.histories()[asset.id] ?? [];
    return prices.length && isNumber(asset.price) ? (asset.price / prices[0].price - 1) * 100 : null;
  }
  number(n: number | null | undefined) { return isNumber(n) ? moneyFormat.format(n) : '—'; }
  qty(n: number | null | undefined) { return isNumber(n) ? quantityFormat.format(n) : '—'; }
  integer(n: number | null | undefined) { return isNumber(n) ? Math.round(n).toLocaleString('en-US') : '—'; }
  signed(n: number | null | undefined, suffix = '') {
    return isNumber(n) ? `${n > 1e-10 ? '+' : ''}${this.number(Math.abs(n) < 1e-10 ? 0 : n)}${suffix}` : '—';
  }
  tone(n: number | null | undefined) { return !isNumber(n) || Math.abs(n) < 1e-10 ? '' : n > 0 ? 'positive' : 'negative'; }
  time(t: number | string | null) {
    const d = t === null ? null : new Date(t);
    return d && Number.isFinite(d.getTime()) ? clockFormat.format(d) : '—';
  }
  date(t: number | string | null) {
    const d = t === null ? null : new Date(t);
    return d && Number.isFinite(d.getTime()) ? dateFormat.format(d) : '—';
  }
  modelName(model: string) { return model.replace(/-\d{4}-\d{2}-\d{2}$/, ''); }
  isBaseline(d: Decision) { return !d.decision.usage && d.decision.reasoning.startsWith('Baseline strategy:'); }
}
