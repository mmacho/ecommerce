import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { describe, expect, it, vi } from 'vitest';
import { AuthService } from './auth.service';
import { authGuard } from './auth.guard';

describe('authGuard', () => {
  it('allows navigation when authenticated', async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { init: vi.fn().mockResolvedValue(undefined), isAuthenticated: () => true },
        },
      ],
    });

    const result = await TestBed.runInInjectionContext(() =>
      authGuard({} as never, { url: '/cart' } as never),
    );
    expect(result).toBe(true);
  });

  it('redirects to login when unauthenticated', async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { init: vi.fn().mockResolvedValue(undefined), isAuthenticated: () => false },
        },
      ],
    });
    const router = TestBed.inject(Router);

    const result = (await TestBed.runInInjectionContext(() =>
      authGuard({} as never, { url: '/cart' } as never),
    )) as ReturnType<Router['createUrlTree']>;
    expect(router.serializeUrl(result)).toContain('/login');
    expect(router.serializeUrl(result)).toContain('redirectTo');
  });
});
