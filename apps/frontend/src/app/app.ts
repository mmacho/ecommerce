import { ChangeDetectionStrategy, Component, effect, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { CartService } from './core/cart/cart.service';
import { NotificationService } from './core/notifications/notification.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly cart = inject(CartService);
  protected readonly notifications = inject(NotificationService);
  private readonly router = inject(Router);

  constructor() {
    // Session-derived state: the cart badge and unread counter follow authentication.
    effect(() => {
      if (this.auth.isAuthenticated()) {
        this.cart.load();
        this.notifications.refreshUnread();
      } else {
        this.cart.reset();
        this.notifications.unread.set(0);
      }
    });
  }

  protected logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/catalog');
  }
}
