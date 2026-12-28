import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { describe, expect, it, vi } from 'vitest';
import { AuthPage } from './auth-page';

describe('AuthPage', () => {
  async function setup() {
    await TestBed.configureTestingModule({
      imports: [AuthPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    const fixture = TestBed.createComponent(AuthPage);
    fixture.detectChanges();
    await fixture.whenStable();
    const http = TestBed.inject(HttpTestingController);
    const router = TestBed.inject(Router);
    return { fixture, http, router };
  }

  it('renders login form by default', async () => {
    const { fixture } = await setup();
    expect(fixture.nativeElement.textContent).toContain('Entra en ShopStack');
    expect(fixture.nativeElement.querySelector('[data-testid="login-email"]')).toBeTruthy();
  });

  it('switches to register mode', async () => {
    const { fixture } = await setup();
    const buttons = fixture.nativeElement.querySelectorAll(
      'button[role="tab"]',
    ) as NodeListOf<HTMLButtonElement>;
    buttons[1].click();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Crea tu cuenta');
  });

  it('submits login and navigates', async () => {
    const { fixture, http, router } = await setup();
    const nav = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    const comp = fixture.componentInstance as unknown as {
      loginModel: { set(v: unknown): void };
      submitLogin(e: Event): Promise<void>;
    };
    comp.loginModel.set({ email: 'user@shopstack.dev', password: 'Customer123!' });
    fixture.detectChanges();

    const promise = comp.submitLogin(new Event('submit'));
    await fixture.whenStable();
    const req = http.expectOne('http://localhost:8080/api/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({ token: 't', email: 'user@shopstack.dev', displayName: 'User', role: 'CUSTOMER' });
    await promise;
    await fixture.whenStable();

    expect(nav).toHaveBeenCalled();
    http.verify();
  });

  it('shows login error on failure', async () => {
    const { fixture, http } = await setup();
    const comp = fixture.componentInstance as unknown as {
      loginModel: { set(v: unknown): void };
      submitLogin(e: Event): Promise<void>;
    };
    comp.loginModel.set({ email: 'user@shopstack.dev', password: 'Customer123!' });
    fixture.detectChanges();

    const promise = comp.submitLogin(new Event('submit'));
    await fixture.whenStable();
    const req = http.expectOne('http://localhost:8080/api/auth/login');
    req.flush({ detail: 'Bad credentials' }, { status: 401, statusText: 'Unauthorized' });
    await promise;
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Bad credentials');
    http.verify();
  });

  it('does not submit invalid login form', async () => {
    const { fixture, http } = await setup();
    const comp = fixture.componentInstance as unknown as { submitLogin(e: Event): Promise<void> };
    await comp.submitLogin(new Event('submit'));
    http.expectNone('http://localhost:8080/api/auth/login');
  });

  it('submits register and navigates', async () => {
    const { fixture, http, router } = await setup();
    const nav = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    const comp = fixture.componentInstance as unknown as {
      switchTo(mode: 'login' | 'register'): void;
      registerModel: { set(v: unknown): void };
      submitRegister(e: Event): Promise<void>;
    };
    comp.switchTo('register');
    comp.registerModel.set({
      email: 'new@shopstack.dev',
      password: 'Customer123!',
      displayName: 'New User',
    });
    fixture.detectChanges();

    const promise = comp.submitRegister(new Event('submit'));
    await fixture.whenStable();
    const req = http.expectOne('http://localhost:8080/api/auth/register');
    req.flush({
      token: 't',
      email: 'new@shopstack.dev',
      displayName: 'New User',
      role: 'CUSTOMER',
    });
    await promise;
    await fixture.whenStable();

    expect(nav).toHaveBeenCalled();
    http.verify();
  });
});
