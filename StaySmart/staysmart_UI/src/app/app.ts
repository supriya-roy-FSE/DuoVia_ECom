import { Component, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { catchError, filter, of } from 'rxjs';
import { environment } from '../environments/environment';
import { HeaderComponent } from './components/header/header.component';
import { LaunchCountdownComponent } from './components/launch-countdown/launch-countdown.component';

interface MaintenanceStatus {
  maintenancePageStatus: 'ON' | 'OFF';
  enabled: boolean;
}

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, HeaderComponent, LaunchCountdownComponent],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly title = signal('DuoVia_ECom');
  private readonly router = inject(Router);
  private readonly http = inject(HttpClient);
  private readonly maintenanceMode = signal(true);
  private readonly currentUrl = signal(this.router.url);
  protected readonly launchStatusMessage = signal('');
  protected readonly showLaunchScreen = computed(
    () => this.maintenanceMode() && !this.currentUrl().startsWith('/admin')
  );

  constructor() {
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe(event => this.currentUrl.set(event.urlAfterRedirects));

    this.http
      .get<MaintenanceStatus>(`${environment.apiBaseUrl}/api/public/maintenance-status`)
      .pipe(catchError(() => of<MaintenanceStatus>({ maintenancePageStatus: 'ON', enabled: true })))
      .subscribe(status => {
        this.maintenanceMode.set(status.enabled || status.maintenancePageStatus === 'ON');
      });
  }

  protected onLaunchReached(): void {
    this.launchStatusMessage.set('DuoVia Styles is now live. The storefront is open.');
    this.maintenanceMode.set(false);
  }
}
