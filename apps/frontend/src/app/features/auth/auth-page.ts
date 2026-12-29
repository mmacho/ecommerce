import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-auth-page',
  templateUrl: './auth-page.html',
  styleUrl: './auth-page.css',
})
export class AuthPage {
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);

  protected readonly busy = signal(false);
  protected readonly error = signal('');

  protected async login(): Promise<void> {
    this.error.set('');
    this.busy.set(true);
    try {
      const redirectTo = this.route.snapshot.queryParamMap.get('redirectTo') ?? '/catalog';
      await this.auth.login(redirectTo);
    } catch {
      this.busy.set(false);
      this.error.set('No se pudo iniciar sesión. Inténtalo de nuevo.');
    }
  }
}
