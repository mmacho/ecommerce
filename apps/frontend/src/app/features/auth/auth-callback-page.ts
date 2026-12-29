import { Component } from '@angular/core';

@Component({
  selector: 'app-auth-callback-page',
  template: `
    <section class="card">
      <h1>Iniciando sesión…</h1>
      <p class="muted">Estamos validando tu sesión con Logto.</p>
    </section>
  `,
})
export class AuthCallbackPage {}
