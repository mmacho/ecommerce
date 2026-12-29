import LogtoClient, { UserScope } from '@logto/browser';
import { Service, computed, signal } from '@angular/core';
import { environment } from '../../../environments/environment';
import type { AuthUser } from '../api/models';

@Service()
export class AuthService {
  private readonly logto = new LogtoClient({
    endpoint: environment.logto.endpoint,
    appId: environment.logto.appId,
    resources: [environment.logto.resource],
    scopes: [UserScope.Email, UserScope.Profile, UserScope.Roles, UserScope.CustomData],
  });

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
      if (this.isCallback()) {
        await this.logto.handleSignInCallback(window.location.href);
        const redirectTo = sessionStorage.getItem('shopstack.redirectTo') ?? '/catalog';
        sessionStorage.removeItem('shopstack.redirectTo');
        window.history.replaceState({}, document.title, redirectTo);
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
    sessionStorage.setItem('shopstack.redirectTo', redirectTo);
    await this.logto.signIn(`${window.location.origin}/callback`);
  }

  async logout(): Promise<void> {
    this.tokenState.set(null);
    this.userState.set(null);
    await this.logto.signOut(window.location.origin);
  }

  token(): string | null {
    return this.tokenState();
  }

  private async refresh(): Promise<void> {
    const authenticated = await this.logto.isAuthenticated();
    if (!authenticated) {
      this.tokenState.set(null);
      this.userState.set(null);
      return;
    }
    const [token, claims] = await Promise.all([
      this.logto.getAccessToken(environment.logto.resource),
      this.logto.getIdTokenClaims(),
    ]);
    this.tokenState.set(token ?? null);
    const roles = (claims?.roles as string[] | undefined) ?? [];
    const role = roles.some((r) => r.toUpperCase() === 'ADMIN') ? 'ADMIN' : 'USER';
    this.userState.set({
      id: claims?.sub ?? '',
      email: claims?.email ?? '',
      displayName: claims?.name ?? claims?.username ?? claims?.email ?? 'Usuario',
      role,
    });
  }

  private isCallback(): boolean {
    const params = new URLSearchParams(window.location.search);
    return window.location.pathname === '/callback' && params.has('code') && params.has('state');
  }
}
