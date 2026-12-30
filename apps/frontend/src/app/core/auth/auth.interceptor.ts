import type { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

const MUTATING = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);

function readCookie(name: string): string | null {
  const escaped = name.replace(/([.$?*|{}()[\]\\/+^])/g, '\\$1');
  const match = document.cookie.match(new RegExp('(?:^|; )' + escaped + '=([^;]*)'));
  return match ? decodeURIComponent(match[1]) : null;
}

/** Attaches bearer token for e2e mode and CSRF/credentials for cookie-based BFF auth. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = inject(AuthService).token();
  const headers: Record<string, string> = {};
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  const xsrf = readCookie('XSRF-TOKEN');
  if (xsrf && MUTATING.has(request.method.toUpperCase())) {
    headers['X-XSRF-TOKEN'] = xsrf;
  }
  return next(request.clone({ withCredentials: true, setHeaders: headers }));
};
