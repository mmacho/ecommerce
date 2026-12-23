import { httpResource } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { apiUrl } from '../../core/api/api';
import type { NotificationPage } from '../../core/api/models';
import { NotificationService } from '../../core/notifications/notification.service';
import { shortDate } from '../../shared/format';

@Component({
  selector: 'app-notifications-page',
  templateUrl: './notifications-page.html',
  styleUrl: './notifications-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotificationsPage {
  private readonly notificationService = inject(NotificationService);

  protected readonly page = signal(0);
  protected readonly pageSize = 10;
  protected readonly shortDate = shortDate;
  protected readonly typeLabel: Record<string, string> = {
    ORDER_CREATED: 'Pedido recibido',
    PAYMENT_SUCCEEDED: 'Pago confirmado',
    PAYMENT_FAILED: 'Pago rechazado',
  };

  protected readonly notifications = httpResource<NotificationPage>(() =>
    apiUrl(
      `/api/notifications?page=${this.page()}&size=${this.pageSize}&sort=createdAt,desc`,
    ),
  );

  constructor() {
    this.notificationService.refreshUnread();
  }

  protected markRead(id: string | undefined): void {
    if (!id) {
      return;
    }
    this.notificationService.markRead(id).subscribe(() => this.notifications.reload());
  }

  protected previous(): void {
    this.page.update((current) => Math.max(0, current - 1));
  }

  protected next(): void {
    this.page.update((current) => current + 1);
  }
}
