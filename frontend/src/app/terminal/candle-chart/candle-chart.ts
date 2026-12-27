import {
  Component,
  AfterViewInit,
  OnDestroy,
  ElementRef,
  ViewChild,
  Input,
  OnChanges,
  SimpleChanges,
  inject,
  signal
} from '@angular/core';

import {
  createChart,
  CandlestickSeries,
  HistogramSeries,
  ColorType,
  CrosshairMode,
  IChartApi,
  ISeriesApi,
  UTCTimestamp
} from 'lightweight-charts';

import { Subscription, timer, switchMap, catchError, of } from 'rxjs';
import { ArenaApi } from '../arena-api';
import { MarketHistory } from '../arena-data';

@Component({
  selector: 'app-candle-chart',
  standalone: true,
  templateUrl: './candle-chart.html',
  styleUrl: './candle-chart.scss'
})
export class CandleChart
  implements AfterViewInit, OnChanges, OnDestroy {

  @Input() ticker = 'BTC';

  @ViewChild('chartContainer')
  private container!: ElementRef<HTMLDivElement>;

  private readonly api = inject(ArenaApi);

  private chart?: IChartApi;
  private candleSeries?: ISeriesApi<'Candlestick'>;
  private volumeSeries?: ISeriesApi<'Histogram'>;

  private subscription?: Subscription;
  private resizeObserver?: ResizeObserver;

  private ready = false;
  private fitPending = true;

  readonly hours = signal(24);
  readonly history = signal<MarketHistory | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');

  private readonly numberFormat = new Intl.NumberFormat(
    'en-US',
    {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    }
  );

  ngAfterViewInit() {
    this.createTerminalChart();
    this.ready = true;
    this.startPolling();
  }

  ngOnChanges(changes: SimpleChanges) {
    if (changes['ticker'] && this.ready) {
      this.startPolling();
    }
  }

  private createTerminalChart() {

    const element = this.container.nativeElement;

    this.chart = createChart(element, {

      width: element.clientWidth,
      height: element.clientHeight || 320,

      layout: {
        background: {
          type: ColorType.Solid,
          color: '#000000'
        },
        textColor: '#ffa52e',
        fontFamily: 'Verdana, Arial, sans-serif',
        fontSize: 11,
        attributionLogo: true
      },

      grid: {
        vertLines: {
          color: '#252525'
        },
        horzLines: {
          color: '#252525'
        }
      },

      crosshair: {
        mode: CrosshairMode.Normal,

        vertLine: {
          color: '#aaaaaa',
          labelBackgroundColor: '#444444'
        },

        horzLine: {
          color: '#aaaaaa',
          labelBackgroundColor: '#444444'
        }
      },

      rightPriceScale: {
        borderColor: '#505050',
        scaleMargins: {
          top: 0.08,
          bottom: 0.27
        }
      },

      timeScale: {
        borderColor: '#505050',
        timeVisible: true,
        secondsVisible: false,
        rightOffset: 3,
        barSpacing: 12
      },

      localization: {
        locale: 'en-US',
        priceFormatter: (price: number) =>
          this.numberFormat.format(price)
      }
    });

    this.candleSeries = this.chart.addSeries(
      CandlestickSeries,
      {
        upColor: '#55e580',
        downColor: '#ff485e',

        borderUpColor: '#55e580',
        borderDownColor: '#ff485e',

        wickUpColor: '#55e580',
        wickDownColor: '#ff485e',

        priceLineColor: '#ffa52e',
        priceLineVisible: true,
        lastValueVisible: true
      }
    );

    this.volumeSeries = this.chart.addSeries(
      HistogramSeries,
      {
        priceFormat: {
          type: 'volume'
        },
        priceScaleId: '',
        priceLineVisible: false,
        lastValueVisible: false
      }
    );

    this.volumeSeries.priceScale().applyOptions({
      scaleMargins: {
        top: 0.78,
        bottom: 0
      }
    });

    this.resizeObserver = new ResizeObserver(() => {
      this.chart?.resize(
        element.clientWidth,
        element.clientHeight
      );
    });

    this.resizeObserver.observe(element);
  }

  private startPolling() {

    this.subscription?.unsubscribe();

    this.history.set(null);
    this.error.set('');
    this.loading.set(true);

    this.candleSeries?.setData([]);
    this.volumeSeries?.setData([]);

    this.fitPending = true;

    this.subscription = timer(0, 60000)
      .pipe(
        switchMap(() =>
          this.api.marketHistory(
            this.ticker,
            this.hours()
          ).pipe(
            catchError(() => {
              this.error.set(
                'MARKET HISTORY UNAVAILABLE'
              );

              this.loading.set(false);

              return of(null);
            })
          )
        )
      )
      .subscribe(history => {

        if (!history) return;

        this.history.set(history);
        this.loading.set(false);
        this.error.set('');

        this.renderHistory(history);
      });
  }

  private renderHistory(history: MarketHistory) {

    const candles = history.candles.map(candle => ({
      time: Math.floor(
        Date.parse(candle.openTime) / 1000
      ) as UTCTimestamp,

      open: candle.open,
      high: candle.high,
      low: candle.low,
      close: candle.close
    }));

    const volume = history.candles.map(candle => ({
      time: Math.floor(
        Date.parse(candle.openTime) / 1000
      ) as UTCTimestamp,

      value: candle.volume,

      color: candle.close >= candle.open
        ? '#286a43'
        : '#842b38'
    }));

    this.candleSeries?.setData(candles);
    this.volumeSeries?.setData(volume);

    if (this.fitPending) {
      this.chart?.timeScale().fitContent();
      this.fitPending = false;
    }
  }

  selectPeriod(hours: number) {

    if (this.hours() === hours) return;

    this.hours.set(hours);

    if (this.ready) {
      this.startPolling();
    }
  }

  fitChart() {
    this.chart?.timeScale().fitContent();
  }

  number(value: number | null | undefined) {
    return value == null
      ? '—'
      : this.numberFormat.format(value);
  }

  signed(value: number | null | undefined) {
    if (value == null) return '—';

    return `${value > 0 ? '+' : ''}${this.number(value)}%`;
  }

  tone(value: number | null | undefined) {
    if (value == null || value === 0) return '';

    return value > 0 ? 'positive' : 'negative';
  }

  ngOnDestroy() {
    this.subscription?.unsubscribe();
    this.resizeObserver?.disconnect();
    this.chart?.remove();
  }
}