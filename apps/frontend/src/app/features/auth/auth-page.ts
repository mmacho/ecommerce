import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { email, form, FormField, minLength, required, submit } from '@angular/forms/signals';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { problemMessage } from '../../core/api/problem';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-auth-page',
  imports: [FormField],
  templateUrl: './auth-page.html',
  styleUrl: './auth-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AuthPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly mode = signal<'login' | 'register'>('login');
  protected readonly busy = signal(false);
  protected readonly error = signal('');

  protected readonly loginModel = signal({ email: '', password: '' });
  protected readonly loginForm = form(this.loginModel, (path) => {
    required(path.email);
    email(path.email);
    required(path.password);
    minLength(path.password, 8);
  });

  protected readonly registerModel = signal({ email: '', password: '', displayName: '' });
  protected readonly registerForm = form(this.registerModel, (path) => {
    required(path.email);
    email(path.email);
    required(path.password);
    minLength(path.password, 8);
    required(path.displayName);
    minLength(path.displayName, 2);
  });

  protected switchTo(mode: 'login' | 'register'): void {
    this.error.set('');
    this.mode.set(mode);
  }

  protected async submitLogin(event: Event): Promise<void> {
    event.preventDefault();
    await submit(this.loginForm, async () => {
      this.busy.set(true);
      this.error.set('');
      try {
        const { email, password } = this.loginModel();
        await firstValueFrom(this.auth.login(email, password));
        await this.router.navigateByUrl(this.redirectTo());
      } catch (error) {
        this.error.set(problemMessage(error));
      } finally {
        this.busy.set(false);
      }
    });
  }

  protected async submitRegister(event: Event): Promise<void> {
    event.preventDefault();
    await submit(this.registerForm, async () => {
      this.busy.set(true);
      this.error.set('');
      try {
        const { email, password, displayName } = this.registerModel();
        await firstValueFrom(this.auth.register(email, password, displayName));
        await this.router.navigateByUrl(this.redirectTo());
      } catch (error) {
        this.error.set(problemMessage(error));
      } finally {
        this.busy.set(false);
      }
    });
  }

  private redirectTo(): string {
    return this.route.snapshot.queryParamMap.get('redirectTo') ?? '/catalog';
  }
}
