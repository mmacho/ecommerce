import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { describe, expect, it, vi } from 'vitest';
import { NotificationService } from '../../core/notifications/notification.service';
import { NotificationsPage } from './notifications-page';

describe('NotificationsPage', () => {
  function setup() {
    const notificationService = {
      unread: signal(1),
      refreshUnread: vi.fn(),
      markRead: vi.fn().mockReturnValue(of({})),
    };
    TestBed.configureTestingModule({
      imports: [NotificationsPage],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: NotificationService, useValue: notificationService },
      ],
    });
    const fixture = TestBed.createComponent(NotificationsPage);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    return { fixture, http, notificationService };
  }

  it('loads notifications on init', async () => {
    const { fixture, http, notificationService } = setup();
    expect(notificationService.refreshUnread).toHaveBeenCalled();
    const req = http.expectOne((r) => r.url.includes('/api/notifications?'));
    req.flush({
      content: [{ id: 'n1', type: 'ORDER_CREATED', subject: 'Hi', read: false, version: 0 }],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
    });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Hi');
    http.verify();
  });

  it('marks notification as read', async () => {
    const { fixture, http, notificationService } = setup();
    http
      .expectOne((r) => r.url.includes('/api/notifications?'))
      .flush({
        content: [{ id: 'n1', type: 'ORDER_CREATED', subject: 'Hi', read: false, version: 2 }],
        page: 0,
        size: 10,
        totalElements: 1,
        totalPages: 1,
      });
    await fixture.whenStable();
    fixture.detectChanges();

    const comp = fixture.componentInstance as unknown as {
      markRead(n: { id?: string; version?: number }): void;
      next(): void;
      previous(): void;
      page(): number;
    };
    (fixture.nativeElement.querySelector('[data-testid="mark-read"]') as HTMLButtonElement).click();
    expect(notificationService.markRead).toHaveBeenCalledWith('n1', 2);

    // page navigation updates signal (httpResource will refetch)
    comp.next();
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.includes('/api/notifications?'))) {
      req.flush({ content: [], page: 1, size: 10, totalElements: 0, totalPages: 1 });
    }
    expect(comp.page()).toBe(1);

    comp.previous();
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.includes('/api/notifications?'))) {
      req.flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 1 });
    }
    expect(comp.page()).toBe(0);
    http.verify();
  });

  it('shows error and retries', async () => {
    const { fixture, http } = setup();
    http
      .expectOne((r) => r.url.includes('/api/notifications?'))
      .flush('boom', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No se pudieron cargar los avisos');

    const retry = Array.from(
      fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.includes('Reintentar')) as HTMLButtonElement;
    retry.click();
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('/api/notifications?'))
      .flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 1 });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[data-testid="notifications-empty"]')).toBeTruthy();
    http.verify();
  });

  it('navigates with pager buttons', async () => {
    const { fixture, http } = setup();
    http
      .expectOne((r) => r.url.includes('/api/notifications?'))
      .flush({
        content: [{ id: 'n1', type: 'ORDER_CREATED', subject: 'Hi', read: true, version: 0 }],
        page: 0,
        size: 10,
        totalElements: 11,
        totalPages: 2,
      });
    await fixture.whenStable();
    fixture.detectChanges();

    const buttons = Array.from(
      fixture.nativeElement.querySelectorAll('button'),
    ) as HTMLButtonElement[];
    const next = buttons.find((b) => b.textContent?.includes('Siguiente'))!;
    const prev = buttons.find((b) => b.textContent?.includes('Anterior'))!;
    next.click();
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.includes('/api/notifications?'))) {
      req.flush({ content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
    }
    fixture.detectChanges();

    prev.click();
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.includes('/api/notifications?'))) {
      req.flush({ content: [], page: 0, size: 10, totalElements: 11, totalPages: 2 });
    }
    http.verify();
  });
});
