import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it, vi } from 'vitest';

const { logtoMock } = vi.hoisted(() => ({
  logtoMock: {
    isAuthenticated: vi.fn().mockResolvedValue(false),
    handleSignInCallback: vi.fn().mockResolvedValue(undefined),
    signIn: vi.fn().mockResolvedValue(undefined),
    signOut: vi.fn().mockResolvedValue(undefined),
    getAccessToken: vi.fn().mockResolvedValue('access-token'),
    getIdTokenClaims: vi.fn().mockResolvedValue({
      sub: 'user-1',
      email: 'user@example.com',
      name: 'User',
      roles: ['USER'],
    }),
  },
}));

vi.mock('@logto/browser', () => ({
  default: class {
    isAuthenticated = logtoMock.isAuthenticated;
    handleSignInCallback = logtoMock.handleSignInCallback;
    signIn = logtoMock.signIn;
    signOut = logtoMock.signOut;
    getAccessToken = logtoMock.getAccessToken;
    getIdTokenClaims = logtoMock.getIdTokenClaims;
  },
  UserScope: { Email: 'email', Profile: 'profile', Roles: 'roles', CustomData: 'custom_data' },
}));

import { AuthService } from './auth.service';
import { afterEach } from 'vitest';

describe('AuthService (Logto)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    logtoMock.isAuthenticated.mockResolvedValue(false);
    localStorage.clear();
    sessionStorage.clear();
    window.history.pushState({}, '', '/');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({});
  });

  it('starts unauthenticated', async () => {
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.user()).toBeNull();
    expect(service.token()).toBeNull();
  });

  it('loads session from Logto when authenticated', async () => {
    logtoMock.isAuthenticated.mockResolvedValue(true);
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(true);
    expect(service.token()).toBe('access-token');
    expect(service.user()?.email).toBe('user@example.com');
    expect(service.isAdmin()).toBe(false);
  });

  it('delegates login/logout to Logto', async () => {
    const service = TestBed.inject(AuthService);
    await service.login('/cart');
    expect(logtoMock.signIn).toHaveBeenCalled();
    await service.logout();
    expect(logtoMock.signOut).toHaveBeenCalled();
    expect(service.isAuthenticated()).toBe(false);
  });

  it('handles callback and restores redirect', async () => {
    window.history.pushState({}, '', '/callback?code=a&state=b');
    sessionStorage.setItem('shopstack.redirectTo', '/orders');
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(logtoMock.handleSignInCallback).toHaveBeenCalled();
    expect(sessionStorage.getItem('shopstack.redirectTo')).toBeNull();
  });

  it('recovers from init errors', async () => {
    logtoMock.isAuthenticated.mockRejectedValueOnce(new Error('boom'));
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.user()).toBeNull();
  });

  it('maps admin role and missing claims safely', async () => {
    logtoMock.isAuthenticated.mockResolvedValue(true);
    logtoMock.getAccessToken.mockResolvedValueOnce(null);
    logtoMock.getIdTokenClaims.mockResolvedValueOnce({
      sub: undefined,
      roles: ['ADMIN'],
      username: 'admin',
    });
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAdmin()).toBe(true);
    expect(service.token()).toBeNull();
    expect(service.user()?.displayName).toBe('admin');
    expect(service.user()?.id).toBe('');
  });

  it('ignores setE2eSession when e2e mode is disabled', async () => {
    const service = TestBed.inject(AuthService);
    await service.init();
    service.setE2eSession('tok', { id: '1', email: 'e@x.com', displayName: 'E', role: 'USER' });
    expect(service.isAuthenticated()).toBe(false);
  });
});

describe('AuthService (e2e mode)', () => {
  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    localStorage.setItem('shopstack.e2e.enabled', 'true');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    localStorage.clear();
    sessionStorage.clear();
  });

  it('restores e2e session from localStorage', async () => {
    localStorage.setItem(
      'shopstack.e2e.auth',
      JSON.stringify({
        token: 't',
        user: { id: '1', email: 'e@x.com', displayName: 'E', role: 'USER' },
      }),
    );
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(true);
    expect(service.token()).toBe('t');
    expect(service.user()?.email).toBe('e@x.com');
  });

  it('sets and clears e2e session', async () => {
    const service = TestBed.inject(AuthService);
    await service.init();
    service.setE2eSession('tok', { id: '1', email: 'e@x.com', displayName: 'E', role: 'ADMIN' });
    expect(service.isAuthenticated()).toBe(true);
    expect(service.isAdmin()).toBe(true);
    await service.logout();
    expect(service.isAuthenticated()).toBe(false);
    expect(localStorage.getItem('shopstack.e2e.auth')).toBeNull();
  });

  it('login stores redirect without calling Logto', async () => {
    const service = TestBed.inject(AuthService);
    await service.login('/cart');
    expect(sessionStorage.getItem('shopstack.redirectTo')).toBe('/cart');
    expect(logtoMock.signIn).not.toHaveBeenCalled();
  });

  it('handles missing/invalid stored session', async () => {
    localStorage.setItem('shopstack.e2e.auth', '{bad');
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.token()).toBeNull();
  });

  it('ignores incomplete stored session payload', async () => {
    localStorage.setItem('shopstack.e2e.auth', JSON.stringify({ token: '', user: {} }));
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(false);
  });
});
