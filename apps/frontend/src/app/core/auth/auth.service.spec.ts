import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthService } from './auth.service';

describe('AuthService (BFF cookie auth)', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
    sessionStorage.clear();
    window.history.pushState({}, '', '/');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
    sessionStorage.clear();
  });

  it('starts unauthenticated when /me returns 401', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('', { status: 401 }));
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.user()).toBeNull();
    expect(service.token()).toBeNull();
  });

  it('loads session from /api/auth/me', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({ id: 'u1', email: 'user@example.com', displayName: 'User', role: 'USER' }),
        {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        },
      ),
    );
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAuthenticated()).toBe(true);
    expect(service.user()?.email).toBe('user@example.com');
    expect(service.isAdmin()).toBe(false);
  });

  it('login redirects to BFF endpoint', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('', { status: 401 }));
    const assign = vi.fn();
    vi.stubGlobal('location', {
      ...window.location,
      origin: 'http://localhost:4200',
      assign,
      pathname: '/',
      search: '',
    });
    const service = TestBed.inject(AuthService);
    await service.login('/cart');
    expect(assign).toHaveBeenCalled();
    const url = String(assign.mock.calls[0][0]);
    expect(url).toContain('/api/auth/login?returnTo=%2Fcart');
  });

  it('logout posts to BFF and clears state', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch');
    fetchMock.mockResolvedValueOnce(
      new Response(
        JSON.stringify({ id: 'u1', email: 'user@example.com', displayName: 'User', role: 'ADMIN' }),
        {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        },
      ),
    );
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }));
    const service = TestBed.inject(AuthService);
    await service.init();
    expect(service.isAdmin()).toBe(true);
    await service.logout();
    expect(service.isAuthenticated()).toBe(false);
    expect(fetchMock).toHaveBeenLastCalledWith(
      expect.stringContaining('/api/auth/logout'),
      expect.objectContaining({ method: 'POST' }),
    );
  });

  it('recovers from init errors', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new Error('boom'));
    const service = TestBed.inject(AuthService);
    await service.init();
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
  });

  it('sets and clears e2e session', async () => {
    const service = TestBed.inject(AuthService);
    await service.init();
    service.setE2eSession('tok', { id: '1', email: 'e@x.com', displayName: 'E', role: 'ADMIN' });
    expect(service.isAuthenticated()).toBe(true);
    await service.logout();
    expect(service.isAuthenticated()).toBe(false);
  });
});
