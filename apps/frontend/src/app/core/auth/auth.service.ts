import { Service, computed, signal } from '@angular/core';
import { environment } from '../../../environments/environment';
import { apiUrl } from '../api/api';
import type { AuthUser } from '../api/models';

interface MeResponse {
  id: string;
  email: string;
  displayName: string;
  role: 'USER' | 'ADMIN';
}

@Service()
export class AuthService {
  private readonly e2eEnabled =
    environment.e2eAuthEnabled === true || localStorage.getItem('shopstack.e2e.enabled') === 'true';
  private readonly tokenState = signal<string | null>(null);
  private readonly userState = signal<AuthUser | null>(null);
  private readonly readyState = signal(false);
  private initPromise: Promise<void> | null = null;

  readonly user = this.userState.asReadonly();
  readonly isAuthenticated = computed(() => this.userState() !== null);
  readonly isAdmin = computed(() => this.userState()?.role === 'ADMIN');
  readonly ready = this.readyState.asReadonly();

  init(): Promise<void> {
    this.initPromise ??= this.doInit();
    return this.initPromise;
  }

  private async doInit(): Promise<void> {
    try {
      if (this.e2eEnabled) {
        this.restoreE2eSession();
        return;
      }
      await this.refresh();
    } catch {
      this.tokenState.set(null);
      this.userState.set(null);
    } finally {
      this.readyState.set(true);
    }
  }

  async login(redirectTo = '/catalog'): Promise<void> {
    if (this.e2eEnabled) {
      sessionStorage.setItem('shopstack.redirectTo', redirectTo);
      return;
    }
    const url = apiUrl(`/api/auth/login?returnTo=${encodeURIComponent(redirectTo)}`);
    window.location.assign(url);
  }

  async logout(): Promise<void> {
    if (this.e2eEnabled) {
      this.tokenState.set(null);
      this.userState.set(null);
      localStorage.removeItem('shopstack.e2e.auth');
      return;
    }
    try {
      await fetch(apiUrl('/api/auth/logout'), {
        method: 'POST',
        credentials: 'include',
        headers: this.csrfHeaders(),
      });
    } finally {
      this.tokenState.set(null);
      this.userState.set(null);
    }
  }

  token(): string | null {
    return this.tokenState();
  }

  setE2eSession(token: string, user: AuthUser): void {
    if (!this.e2eEnabled) return;
    this.tokenState.set(token);
    this.userState.set(user);
    localStorage.setItem('shopstack.e2e.auth', JSON.stringify({ token, user }));
    this.readyState.set(true);
  }

  private restoreE2eSession(): void {
    const raw = localStorage.getItem('shopstack.e2e.auth');
    if (!raw) {
      this.tokenState.set(null);
      this.userState.set(null);
      return;
    }
    try {
      const parsed = JSON.parse(raw) as { token: string; user: AuthUser };
      if (parsed?.token && parsed?.user?.email) {
        this.tokenState.set(parsed.token);
        this.userState.set(parsed.user);
      }
    } catch {
      localStorage.removeItem('shopstack.e2e.auth');
      this.tokenState.set(null);
      this.userState.set(null);
    }
  }

  private async refresh(): Promise<void> {
    const res = await fetch(apiUrl('/api/auth/me'), { credentials: 'include' });
    if (!res.ok) {
      this.userState.set(null);
      return;
    }
    const me = (await res.json()) as MeResponse;
    if (!me?.id) {
      this.userState.set(null);
      return;
    }
    this.userState.set({
      id: me.id,
      email: me.email ?? '',
      displayName: me.displayName ?? me.email ?? 'Usuario',
      role: me.role === 'ADMIN' ? 'ADMIN' : 'USER',
    });
  }

  private csrfHeaders(): Record<string, string> {
    const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return match ? { 'X-XSRF-TOKEN': decodeURIComponent(match[1]) } : {};
  }
}
