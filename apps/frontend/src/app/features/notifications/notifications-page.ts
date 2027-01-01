import { httpResource } from '@angular/common/http';
import type { OnInit } from '@angular/core';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { apiUrl } from '../../core/api/api';
import type { NotificationPage } from '../../core/api/models';
import { NotificationService } from '../../core/notifications/notification.service';
import { shortDate } from '../../shared/format';

@Component({
  selector: 'app-notifications-page',
  imports: [RouterLink],
  templateUrl: './notifications-page.html',
  styleUrl: './notifications-page.css',
})
export class NotificationsPage implements OnInit {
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
    apiUrl(`/api/notifications?page=${this.page()}&size=${this.pageSize}&sort=createdAt,desc`),
  );

  ngOnInit(): void {
    this.notificationService.refreshUnread();
  }

  protected markRead(notification: { id?: string; version?: number }): void {
    if (!notification.id || notification.version === undefined) {
      return;
    }
    this.notificationService.markRead(notification.id, notification.version).subscribe({
      next: () => this.notifications.reload(),
      error: () => this.notifications.reload(),
    });
  }

  protected previous(): void {
    this.page.update((current) => Math.max(0, current - 1));
  }

  protected next(): void {
    this.page.update((current) => current + 1);
  }

  protected retry(): void {
    this.notifications.reload();
  }
}
