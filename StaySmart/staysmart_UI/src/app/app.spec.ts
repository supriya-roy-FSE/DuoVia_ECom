import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { App } from './app';
import { LAUNCH_AT } from './components/launch-countdown/launch-countdown.component';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([{ path: 'admin/login', children: [] }]),
        provideHttpClient(),
        provideHttpClientTesting()
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('shows the countdown when the backend switch is ON', async () => {
    const now = vi.spyOn(Date, 'now').mockReturnValue(Date.parse('2027-01-02T12:00:00+05:30'));
    const fixture = TestBed.createComponent(App);
    const http = TestBed.inject(HttpTestingController);

    fixture.detectChanges();
    fixture.componentInstance['maintenanceMode'].set(false);
    http.expectOne('http://localhost:8080/api/public/maintenance-status').flush({
      maintenancePageStatus: 'ON',
      enabled: true
    });
    await fixture.whenStable();
    fixture.detectChanges();

    const maintenancePage = fixture.nativeElement.querySelector('app-launch-countdown') as HTMLElement;
    expect(maintenancePage).toBeTruthy();
    expect(getComputedStyle(maintenancePage).overflowY).toBe('auto');
    expect(getComputedStyle(maintenancePage).overflowX).toBe('hidden');
    fixture.destroy();
    now.mockRestore();
  });

  it('opens the storefront when the countdown reaches its deadline', async () => {
    vi.useFakeTimers();
    vi.setSystemTime(LAUNCH_AT - 1000);
    const fixture = TestBed.createComponent(App);
    const http = TestBed.inject(HttpTestingController);

    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/public/maintenance-status').flush({
      maintenancePageStatus: 'ON',
      enabled: true
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('app-launch-countdown')).toBeTruthy();

    await vi.advanceTimersByTimeAsync(1000);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('app-launch-countdown')).toBeNull();
    expect(fixture.nativeElement.querySelector('app-header')).toBeTruthy();
    fixture.destroy();
    vi.useRealTimers();
  });

  it('shows the main app when the backend switch is OFF', () => {
    const fixture = TestBed.createComponent(App);
    const http = TestBed.inject(HttpTestingController);

    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/public/maintenance-status').flush({
      maintenancePageStatus: 'OFF',
      enabled: false
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('app-launch-countdown')).toBeNull();
    expect(fixture.nativeElement.querySelector('app-header')).toBeTruthy();
  });

  it('keeps the admin login reachable while maintenance is ON', async () => {
    const fixture = TestBed.createComponent(App);
    const http = TestBed.inject(HttpTestingController);
    const router = TestBed.inject(Router);

    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/public/maintenance-status').flush({
      maintenancePageStatus: 'ON',
      enabled: true
    });

    await router.navigateByUrl('/admin/login');
    fixture.detectChanges();

    expect(router.url).toBe('/admin/login');
    expect(fixture.nativeElement.querySelector('app-launch-countdown')).toBeNull();
  });
});
