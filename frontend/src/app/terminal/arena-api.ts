import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { catchError, forkJoin, map, of, timeout } from 'rxjs';

import {
  Agent,
  Asset,
  Portfolio,
  Trade,
  Decision,
  MarketHistory,
  unwrap
} from './arena-data';

@Injectable({ providedIn: 'root' })
export class ArenaApi {

  private readonly http = inject(HttpClient);

  private list<T>(path: string) {
    return this.http
      .get<T[] | { value: T[] }>(path)
      .pipe(
        timeout(12000),
        map(response => unwrap<T>(response))
      );
  }

  snapshot() {
    return forkJoin({
      agents: this.list<Agent>('/api/agents'),
      assets: this.list<Asset>('/api/assets'),
      portfolios: this.list<Portfolio>('/api/portfolios'),
      trades: this.list<Trade>('/api/trades'),
      decisions: this.list<Decision>('/api/decisions')
    });
  }

  health() {
    return this.http
      .get<{ status: string }>('/actuator/health')
      .pipe(
        timeout(10000),
        map(r => r.status || 'UNKNOWN'),
        catchError(() => of('UNAVAILABLE'))
      );
  }

  marketHistory(ticker: string, hours = 24) {
    return this.http
      .get<MarketHistory>(
        `/api/market/${encodeURIComponent(ticker)}/candles`,
        {
          params: {
            hours: hours.toString()
          }
        }
      )
      .pipe(timeout(15000));
  }
}