# notifications Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Bandeja reactiva a eventos de pedido

El módulo DEBE escuchar `OrderCreatedEvent` y persistir una notificación de tipo `ORDER_CREATED`
para el usuario, con asunto y cuerpo legibles. NO DEBE llamar al servicio de pedidos: solo consume
el evento público.

#### Scenario: Pedido creado

- **WHEN** se crea un pedido
- **THEN** aparece una notificación `ORDER_CREATED` en la bandeja del usuario
- **AND** la notificación referencia el `orderId`

### Requirement: Bandeja reactiva a eventos de pago

DEBE escuchar `PaymentSucceededEvent` y `PaymentFailedEvent` y persistir respectivamente
`PAYMENT_SUCCEEDED` y `PAYMENT_FAILED`, incluyendo el motivo del fallo.

#### Scenario: Pago confirmado

- **WHEN** el pago se aprueba
- **THEN** se crea una notificación `PAYMENT_SUCCEEDED`

#### Scenario: Pago rechazado

- **WHEN** el pago falla por fondos o timeout
- **THEN** se crea una notificación `PAYMENT_FAILED`
- **AND** el cuerpo menciona el motivo

### Requirement: Idempotencia

Como el outbox entrega al menos una vez, una notificación DEBE ser única por `(orderId, type)`.
Un evento duplicado DEBE ignorarse sin crear otra fila ni otro email. La regla DEBE reforzarse con
un índice único parcial en base de datos.

#### Scenario: Evento redelivered

- **WHEN** el mismo `PaymentSucceededEvent` se entrega dos veces
- **THEN** existe una sola notificación `PAYMENT_SUCCEEDED` para ese pedido

### Requirement: Consulta de la bandeja

`GET /api/notifications` DEBE devolver solo las notificaciones del usuario autenticado, paginadas y
ordenables. `GET /api/notifications/unread-count` DEBE devolver `{ "unread": n }`.
`PATCH /api/notifications/{id}/read` DEBE marcar como leída solo una notificación propia (404 si no
existe o es de otro usuario).

#### Scenario: Aislamiento

- **WHEN** el usuario B consulta su bandeja
- **THEN** no ve notificaciones de A

#### Scenario: Marcar leída

- **WHEN** el dueño marca una notificación
- **THEN** `read = true`
- **AND** el contador de no leídas disminuye

### Requirement: Email simulado con Mailpit

Cuando `app.notifications.email-enabled=true`, DEBE enviarse un email al `customerEmail` mediante
SMTP (Mailpit en local, visible en `http://localhost:8025`). Si el envío falla, el fallo DEBE
registrarse en logs pero la notificación persistida y el evento NO DEBEN revertirse.

#### Scenario: Mailpit local

- **WHEN** se crea un pedido con el perfil local
- **THEN** Mailpit muestra un correo con asunto `[ShopStack] ...`

#### Scenario: SMTP caído

- **WHEN` no hay servidor SMTP
- **THEN** el evento se considera procesado
- **AND** la notificación permanece en la bandeja
- **AND** se registra un warning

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
