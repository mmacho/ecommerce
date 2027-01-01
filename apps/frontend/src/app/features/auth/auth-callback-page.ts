import { Component } from '@angular/core';

@Component({
  selector: 'app-auth-callback-page',
  template: `
    <section class="auth-callback card">
      <p class="eyebrow">Acceso</p>
      <h1>Iniciando sesión...</h1>
      <p class="muted" role="status" aria-live="polite">
        Estamos validando tu sesión con Logto. En unos segundos continuarás.
      </p>
    </section>
  `,
  styles: `
    .auth-callback {
      max-width: 480px;
      margin: 2.5rem auto;
      padding: 1.75rem;
      display: grid;
      gap: 0.75rem;
    }
  `,
})
export class AuthCallbackPage {}
