import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { NotificationService } from './notification.service';

describe('NotificationService', () => {
  let service: NotificationService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NotificationService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('refreshes unread count', () => {
    service.refreshUnread();

    const req = http.expectOne('http://localhost:8080/api/notifications/unread-count');
    expect(req.request.method).toBe('GET');
    req.flush({ unread: 4 });

    expect(service.unread()).toBe(4);
  });

  it('sets unread to 0 on refresh error', () => {
    service.refreshUnread();

    const req = http.expectOne('http://localhost:8080/api/notifications/unread-count');
    req.flush('boom', { status: 500, statusText: 'Server Error' });

    expect(service.unread()).toBe(0);
  });

  it('marks notification as read and refreshes unread count', () => {
    service.markRead('n1', 2).subscribe();

    const patch = http.expectOne('http://localhost:8080/api/notifications/n1/read');
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.headers.get('If-Match')).toBe('"2"');
    patch.flush({ id: 'n1', read: true, version: 3 });

    const refresh = http.expectOne('http://localhost:8080/api/notifications/unread-count');
    refresh.flush({ unread: 0 });

    expect(service.unread()).toBe(0);
  });
});
