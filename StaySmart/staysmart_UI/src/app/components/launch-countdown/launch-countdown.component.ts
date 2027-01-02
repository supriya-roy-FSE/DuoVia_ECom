import { ChangeDetectionStrategy, ChangeDetectorRef, Component, OnDestroy, OnInit, inject, output, signal } from '@angular/core';

export const LAUNCH_AT = Date.parse('2027-01-26T00:00:00+05:30');

export interface CountdownParts {
  days: number;
  hours: number;
  minutes: number;
  seconds: number;
}

export function getCountdownParts(millisecondsRemaining: number): CountdownParts {
  const totalSeconds = Math.max(0, Math.floor(millisecondsRemaining / 1000));

  return {
    days: Math.floor(totalSeconds / 86_400),
    hours: Math.floor((totalSeconds % 86_400) / 3_600),
    minutes: Math.floor((totalSeconds % 3_600) / 60),
    seconds: totalSeconds % 60
  };
}

@Component({
  selector: 'app-launch-countdown',
  standalone: true,
  templateUrl: './launch-countdown.component.html',
  styleUrl: './launch-countdown.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LaunchCountdownComponent implements OnInit, OnDestroy {
  readonly launchReached = output<void>();
  protected readonly initialized = signal(false);
  protected readonly countdown = signal<CountdownParts>({ days: 0, hours: 0, minutes: 0, seconds: 0 });
  private readonly changeDetector = inject(ChangeDetectorRef);
  private intervalId: number | undefined;
  private visibilityHandler: (() => void) | undefined;

  constructor() {
    if (typeof window !== 'undefined') {
      this.startTimer();
    }
  }

  ngOnInit(): void {
    if (typeof window !== 'undefined' && this.intervalId === undefined) {
      this.startTimer();
    }
  }

  private startTimer(): void {
    this.updateCountdown();

    if (Date.now() < LAUNCH_AT) {
      this.intervalId = window.setInterval(() => this.updateCountdown(), 1000);

      this.visibilityHandler = () => {
        if (document.visibilityState === 'visible') {
          this.updateCountdown();
        }
      };
      document.addEventListener('visibilitychange', this.visibilityHandler);
    }
  }

  ngOnDestroy(): void {
    if (this.intervalId !== undefined) {
      window.clearInterval(this.intervalId);
    }
    if (this.visibilityHandler) {
      document.removeEventListener('visibilitychange', this.visibilityHandler);
    }
  }

  protected format(value: number): string {
    return value.toString().padStart(2, '0');
  }

  private updateCountdown(): void {
    const millisecondsRemaining = LAUNCH_AT - Date.now();
    this.countdown.set(getCountdownParts(millisecondsRemaining));
    this.initialized.set(true);
    this.changeDetector.markForCheck();

    if (millisecondsRemaining <= 0) {
      if (this.intervalId !== undefined) {
        window.clearInterval(this.intervalId);
        this.intervalId = undefined;
      }
      this.launchReached.emit();
    }
  }
}