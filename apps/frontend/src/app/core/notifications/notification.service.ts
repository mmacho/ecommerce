import { HttpClient } from '@angular/common/http';
import { Service, inject, signal } from '@angular/core';
import type { Observable } from 'rxjs';
import { tap } from 'rxjs';
import { apiUrl } from '../api/api';
import type { Notification } from '../api/models';

@Service()
export class NotificationService {
  private readonly http = inject(HttpClient);
  readonly unread = signal(0);

  refreshUnread(): void {
    this.http.get<{ unread: number }>(apiUrl('/api/notifications/unread-count')).subscribe({
      next: (response) => this.unread.set(response.unread),
      error: () => this.unread.set(0),
    });
  }

  markRead(id: string, version: number): Observable<Notification> {
    return this.http
      .patch<Notification>(
        apiUrl(`/api/notifications/${id}/read`),
        {},
        { headers: { 'If-Match': `"${version}"` } },
      )
      .pipe(tap(() => this.refreshUnread()));
  }
}
