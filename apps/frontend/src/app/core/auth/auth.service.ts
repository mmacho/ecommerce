import LogtoClient, { UserScope } from '@logto/browser';
import { Service, computed, signal } from '@angular/core';
import { environment } from '../../../environments/environment';
import type { AuthUser } from '../api/models';

@Service()
export class AuthService {
  private readonly e2eEnabled =
    environment.e2eAuthEnabled === true || localStorage.getItem('shopstack.e2e.enabled') === 'true';
  private readonly logto = this.e2eEnabled
    ? null
    : new LogtoClient({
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
      if (this.e2eEnabled) {
        this.restoreE2eSession();
        return;
      }
      if (this.isCallback()) {
        await this.logto!.handleSignInCallback(window.location.href);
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
    if (this.e2eEnabled) {
      sessionStorage.setItem('shopstack.redirectTo', redirectTo);
      return;
    }
    sessionStorage.setItem('shopstack.redirectTo', redirectTo);
    await this.logto!.signIn(`${window.location.origin}/callback`);
  }

  async logout(): Promise<void> {
    this.tokenState.set(null);
    this.userState.set(null);
    if (this.e2eEnabled) {
      localStorage.removeItem('shopstack.e2e.auth');
      return;
    }
    await this.logto!.signOut(window.location.origin);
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
    const authenticated = await this.logto!.isAuthenticated();
    if (!authenticated) {
      this.tokenState.set(null);
      this.userState.set(null);
      return;
    }
    const [token, claims] = await Promise.all([
      this.logto!.getAccessToken(environment.logto.resource),
      this.logto!.getIdTokenClaims(),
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
