import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class AdminAuthService {
  private readonly sessionKey = 'duovia_admin_session';
  readonly isLoggedIn = signal(this.hasSession());

  login(authToken: string): boolean {
    if (!authToken.trim()) {
      this.isLoggedIn.set(false);
      return false;
    }

    if (typeof sessionStorage !== 'undefined') {
      sessionStorage.setItem(this.sessionKey, authToken);
    }
    this.isLoggedIn.set(true);
    return true;
  }

  logout(): void {
    if (typeof sessionStorage !== 'undefined') {
      sessionStorage.removeItem(this.sessionKey);
    }
    this.isLoggedIn.set(false);
  }

  getAuthToken(): string | null {
    if (typeof sessionStorage === 'undefined') {
      return null;
    }
    const token = sessionStorage.getItem(this.sessionKey);
    return token && token.trim() ? token : null;
  }

  canActivate(): boolean {
    const active = this.hasSession();
    this.isLoggedIn.set(active);
    return active;
  }

  private hasSession(): boolean {
    return typeof sessionStorage !== 'undefined' && !!sessionStorage.getItem(this.sessionKey);
  }
}
