import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  afterEach(() => {
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';
  });

  it('adds bearer token for e2e mode and credentials', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { token: () => 'jwt-token' } },
      ],
    });

    const http = TestBed.inject(HttpClient);
    const ctrl = TestBed.inject(HttpTestingController);
    http.get('/api/test').subscribe();
    const req = ctrl.expectOne('/api/test');
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-token');
    expect(req.request.withCredentials).toBe(true);
    req.flush({});
    ctrl.verify();
  });

  it('adds CSRF header on mutating request when cookie exists', () => {
    document.cookie = 'XSRF-TOKEN=csrf123; path=/';
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { token: () => null } },
      ],
    });

    const http = TestBed.inject(HttpClient);
    const ctrl = TestBed.inject(HttpTestingController);
    http.post('/api/test', {}).subscribe();
    const req = ctrl.expectOne('/api/test');
    expect(req.request.headers.get('X-XSRF-TOKEN')).toBe('csrf123');
    expect(req.request.withCredentials).toBe(true);
    req.flush({});
    ctrl.verify();
  });
});
