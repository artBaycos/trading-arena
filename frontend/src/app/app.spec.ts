import { TestBed, fakeAsync, tick, discardPeriodicTasks } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { App } from './app';

describe('Trading Arena terminal', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());
  it('loads all read-only endpoints and renders a real portfolio', fakeAsync(() => {
    TestBed.configureTestingModule({ imports:[App], providers:[provideHttpClient(), provideHttpClientTesting()] });
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();
    tick(0);
    const http=TestBed.inject(HttpTestingController);
    http.expectOne('/api/agents').flush([{id:'a',name:'Kaori'}]);
    http.expectOne('/api/assets').flush([{id:'btc',name:'Bitcoin',ticker:'BTC',price:50000}]);
    http.expectOne('/api/portfolios').flush([{id:'p',agentId:'a',balance:1000}]);
    http.expectOne('/api/trades').flush([]);
    http.expectOne('/api/decisions').flush([]);
    http.expectOne('/actuator/health').flush({status:'UP'});
    fixture.detectChanges();
    expect(fixture.componentInstance.connection()).toBe('LIVE');
    expect(fixture.componentInstance.standings()[0].equity).toBe(1000);
    expect(fixture.nativeElement.textContent).toContain('Kaori');
    fixture.destroy();
    discardPeriodicTasks();
  }));
  it('shows an offline state rather than fabricated data on failure', fakeAsync(()=>{
    TestBed.configureTestingModule({ imports:[App], providers:[provideHttpClient(), provideHttpClientTesting()] });
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();tick(0);
    const http=TestBed.inject(HttpTestingController);
    const reqs=http.match(r=>r.url.startsWith('/api/'));
    expect(reqs.length).toBe(5);
    reqs[0].flush('unavailable',{status:503,statusText:'Service Unavailable'});
    http.expectOne('/actuator/health').flush({status:'DOWN'});
    fixture.detectChanges();
    expect(fixture.componentInstance.connection()).toBe('OFFLINE');
    expect(fixture.componentInstance.standings().length).toBe(0);
    expect(fixture.nativeElement.textContent).toContain('HTTP 503');
    fixture.destroy();discardPeriodicTasks();
  }));
});
