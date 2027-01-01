import { Component, effect, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { CartService } from './core/cart/cart.service';
import { NotificationService } from './core/notifications/notification.service';
import { FeedbackService } from './core/ui/feedback.service';
import { environment } from '../environments/environment';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly cart = inject(CartService);
  protected readonly notifications = inject(NotificationService);
  protected readonly feedback = inject(FeedbackService);
  protected readonly version = environment.version;

  // Session-derived state: the cart badge and unread counter follow authentication.
  protected readonly sessionSync = effect(() => {
    if (this.auth.isAuthenticated()) {
      this.cart.load();
      this.notifications.refreshUnread();
    } else {
      this.cart.reset();
      this.notifications.unread.set(0);
    }
  });

  protected async logout(): Promise<void> {
    await this.auth.logout();
  }
}
