import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { describe, expect, it, vi } from 'vitest';
import { AuthPage } from './auth-page';
import { AuthService } from '../../core/auth/auth.service';

describe('AuthPage (Logto)', () => {
  async function setup() {
    const login = vi.fn().mockResolvedValue(undefined);
    await TestBed.configureTestingModule({
      imports: [AuthPage],
      providers: [provideRouter([]), { provide: AuthService, useValue: { login } }],
    }).compileComponents();
    const fixture = TestBed.createComponent(AuthPage);
    fixture.detectChanges();
    await fixture.whenStable();
    return { fixture, login };
  }

  it('renders Logto login action', async () => {
    const { fixture } = await setup();
    expect(fixture.nativeElement.textContent).toContain('Entra en ShopStack');
    expect(fixture.nativeElement.querySelector('[data-testid="login-submit"]')).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Logto');
  });

  it('delegates login to AuthService', async () => {
    const { fixture, login } = await setup();
    const button = fixture.nativeElement.querySelector(
      '[data-testid="login-submit"]',
    ) as HTMLButtonElement;
    button.click();
    await fixture.whenStable();
    expect(login).toHaveBeenCalled();
  });
});
