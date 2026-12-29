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

describe('AuthService (Logto)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    logtoMock.isAuthenticated.mockResolvedValue(false);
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
});
