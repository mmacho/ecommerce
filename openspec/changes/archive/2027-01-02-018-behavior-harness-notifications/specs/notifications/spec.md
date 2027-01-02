# Spec delta — notifications behavior harness (F4)

## ADDED Requirements

### Requirement: Notification access is authenticated and owner-scoped
Los endpoints de notificaciones DEBEN exigir autenticaci?n y exponer solo datos del propietario.
#### Scenario: Unauthenticated access is rejected
- **WHEN** an unauthenticated client calls a notifications endpoint
- **THEN** API responds 401

#### Scenario: List and unread count expose only the owner's notifications
- **WHEN** two users have notifications
- **THEN** list and unread-count responses contain only the authenticated user's data

### Requirement: Notification mark-read does not leak existence (BOLA)
Marcar una notificaci?n como le?da DEBE responder 404 ante acceso cross-user para no revelar existencia.
#### Scenario: Cross-user mark-read
- **WHEN** an authenticated user marks another user's notification as read with a valid If-Match
- **THEN** API responds 404 (not 403) and the notification remains unread

### Requirement: Notification mark-read enforces optimistic preconditions
Marcar una notificaci?n como le?da DEBE exigir `If-Match` v?lido y rechazar precondiciones ausentes/malformadas/obsoletas.
#### Scenario: Missing/malformed/stale If-Match
- **WHEN** the owner marks a notification as read with missing, malformed, or stale If-Match
- **THEN** API responds 428, 400, or 412 respectively and state is unchanged for rejected requests
