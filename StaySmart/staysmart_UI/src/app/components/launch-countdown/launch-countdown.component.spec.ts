import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { getCountdownParts, LAUNCH_AT, LaunchCountdownComponent } from './launch-countdown.component';

describe('getCountdownParts', () => {
  it('targets January 26, 2027 at midnight India Standard Time', () => {
    expect(LAUNCH_AT).toBe(Date.parse('2027-01-26T00:00:00+05:30'));
  });

  it('puts the Republic Day launch date and DuoVia Studio identity at the center of the page', () => {
    vi.useFakeTimers();
    vi.setSystemTime(Date.parse('2027-01-02T12:00:00+05:30'));

    const fixture = TestBed.createComponent(LaunchCountdownComponent);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('h1')?.textContent).toContain('DuoVia Studio');
    expect(page.querySelector('h1')?.textContent).toContain('26 Jan');
    expect(page.querySelector('.republic-day')?.textContent).toContain('India’s Republic Day');
    expect(page.querySelector('.countdown-card h2')?.textContent).toContain('Our launch');
    expect(page.querySelector('.card-footer')?.textContent).toContain('26 January 2027');

    fixture.destroy();
    vi.useRealTimers();
  });

  it('splits the remaining time into days, hours, minutes, and seconds', () => {
    expect(getCountdownParts(2 * 86_400_000 + 3 * 3_600_000 + 4 * 60_000 + 5_000)).toEqual({
      days: 2,
      hours: 3,
      minutes: 4,
      seconds: 5
    });
  });

  it('returns zeroes after the launch time has passed', () => {
    expect(getCountdownParts(-1)).toEqual({ days: 0, hours: 0, minutes: 0, seconds: 0 });
  });

  it('discards fractional seconds', () => {
    expect(getCountdownParts(1_999)).toEqual({ days: 0, hours: 0, minutes: 0, seconds: 1 });
  });

  it('announces the launch when the deadline has passed', () => {
    vi.useFakeTimers();
    vi.setSystemTime(LAUNCH_AT + 1);

    const fixture = TestBed.createComponent(LaunchCountdownComponent);
    const launchReached = vi.fn();
    fixture.componentInstance.launchReached.subscribe(launchReached);
    fixture.detectChanges();

    expect(launchReached).toHaveBeenCalledOnce();
    fixture.destroy();
    vi.useRealTimers();
  });
});