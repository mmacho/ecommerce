import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('starts unauthenticated when storage is empty', () => {
    const service = TestBed.inject(AuthService);
    expect(service.isAuthenticated()).toBe(false);
    expect(service.isAdmin()).toBe(false);
    expect(service.user()).toBeNull();
    expect(service.token()).toBeNull();
  });

  it('restores user from storage and drops invalid JSON', () => {
    localStorage.setItem('shopstack.token', 'saved-token');
    localStorage.setItem('shopstack.user', '{bad-json');
    const service = TestBed.inject(AuthService);

    expect(service.token()).toBe('saved-token');
    expect(service.user()).toBeNull();
    expect(localStorage.getItem('shopstack.user')).toBeNull();
  });

  it('stores token and user on login', () => {
    const service = TestBed.inject(AuthService);
    let responseUser: string | undefined;

    service.login('user@example.com', 'Secret123!').subscribe((response) => {
      responseUser = response.user?.email;
    });

    const req = http.expectOne('http://localhost:8080/api/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({
      accessToken: 'jwt-token',
      user: { id: 'u1', email: 'user@example.com', displayName: 'User', role: 'CUSTOMER' },
    });

    expect(responseUser).toBe('user@example.com');
    expect(service.token()).toBe('jwt-token');
    expect(service.user()?.email).toBe('user@example.com');
    expect(service.isAuthenticated()).toBe(true);
    expect(service.isAdmin()).toBe(false);
  });

  it('ignores incomplete auth response', () => {
    const service = TestBed.inject(AuthService);

    service.login('user@example.com', 'Secret123!').subscribe();
    const req = http.expectOne('http://localhost:8080/api/auth/login');
    req.flush({ accessToken: 'jwt-token' });

    expect(service.token()).toBeNull();
    expect(service.user()).toBeNull();
  });

  it('stores token and user on register', () => {
    const service = TestBed.inject(AuthService);
    service.register('new@example.com', 'Secret123!', 'New').subscribe();

    const req = http.expectOne('http://localhost:8080/api/auth/register');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      email: 'new@example.com',
      password: 'Secret123!',
      displayName: 'New',
    });
    req.flush({
      accessToken: 'jwt-token-2',
      user: { id: 'u2', email: 'new@example.com', displayName: 'New', role: 'ADMIN' },
    });

    expect(service.isAdmin()).toBe(true);
    expect(localStorage.getItem('shopstack.token')).toBe('jwt-token-2');
  });

  it('clears session on logout', () => {
    const service = TestBed.inject(AuthService);
    localStorage.setItem('shopstack.token', 't');
    localStorage.setItem(
      'shopstack.user',
      JSON.stringify({ id: 'u1', email: 'a@b.com', role: 'CUSTOMER' }),
    );

    service.logout();

    expect(service.token()).toBeNull();
    expect(service.user()).toBeNull();
    expect(service.isAuthenticated()).toBe(false);
  });
});
