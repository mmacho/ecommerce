# checkout Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Creación de pedido con clave de idempotencia

`POST /api/orders` DEBE exigir el header `Idempotency-Key` y un JWT válido. La clave DEBE ser única
en la tabla `orders`. Repetir la petición con la misma clave y el mismo usuario DEBE devolver el
mismo pedido sin volver a reservar stock. Reutilizarla desde otro usuario DEBE devolver 409.

#### Scenario: Primera petición

- **WHEN** un usuario envía líneas válidas con una clave nueva
- **THEN** recibe 201 con `id`, `status: PENDING_PAYMENT`, `total` y `paymentIntentId`

#### Scenario: Reintento del cliente

- **WHEN** repite exactamente la petición (misma clave)
- **THEN** recibe el mismo `id`
- **AND** el stock se ha reservado una sola vez

#### Scenario: Clave ajena

- **WHEN** otro usuario reutiliza la clave
- **THEN** recibe 409

#### Scenario: Sin clave

- **WHEN** falta el header
- **THEN** recibe 400

### Requirement: Reserva atómica de stock

La creación del pedido DEBE reservar todas las líneas dentro de la misma transacción que inserta el
pedido y crea el pago. Si cualquier paso falla, la transacción completa DEBE revertirse y el stock
DEBE quedar como estaba, sin compensaciones manuales.

#### Scenario: Una línea sin stock

- **WHEN** el pedido tiene 2 líneas y la segunda no tiene stock
- **THEN** recibe 409
- **AND** la primera línea no queda reservada
- **AND** no existe pedido ni payment intent

### Requirement: Máquina de estados

Un pedido DEBE estar exactamente en uno de: `PENDING_PAYMENT`, `PAID`, `PAYMENT_FAILED`,
`CANCELLED`. Las transiciones permitidas son:

- `PENDING_PAYMENT → PAID` (pago aprobado)
- `PENDING_PAYMENT → PAYMENT_FAILED` (rechazo, timeout o error de pasarela)
- `PENDING_PAYMENT → CANCELLED` (cancelación del usuario)
- Estados terminales → cualquier otro estado DEBE ser rechazado con 409.

#### Scenario: Intento de cancelar un pedido pagado

- **WHEN** el usuario cancela un pedido en `PAID`
- **THEN** recibe 409 y el pedido sigue `PAID`

### Requirement: Compensación al fallar el pago

Cuando llega `PaymentFailedEvent` para un pedido `PENDING_PAYMENT`, el sistema DEBE marcarlo
`PAYMENT_FAILED` y liberar el stock reservado. El listener DEBE ser idempotente: un evento
duplicado no DEBE liberar stock dos veces.

#### Scenario: Rechazo

- **WHEN** el pago es rechazado
- **THEN** el pedido queda `PAYMENT_FAILED` con `failureReason`
- **AND** el stock vuelve al valor previo al pedido

#### Scenario: Evento duplicado

- **WHEN** el mismo `PaymentFailedEvent` se entrega dos veces
- **THEN** el stock solo se libera una vez

### Requirement: Pago aprobado consolida la reserva

Cuando llega `PaymentSucceededEvent` para un pedido `PENDING_PAYMENT`, DEBE pasar a `PAID` y el
stock DEBE permanecer descontado.

#### Scenario: Pago aprobado

- **WHEN** el pago se aprueba
- **THEN** `status = PAID`
- **AND** el stock no se incrementa

### Requirement: Cancelación

`POST /api/orders/{id}/cancel` DEBE permitir al dueño (o a un `ADMIN`) cancelar un pedido
`PENDING_PAYMENT`, liberar stock y cancelar el payment intent pendiente.

#### Scenario: Cancelación

- **WHEN** el dueño cancela un pedido pendiente
- **THEN** el pedido queda `CANCELLED`
- **AND** el stock vuelve a su valor anterior

### Requirement: Consulta aislada por usuario

`GET /api/orders` DEBE devolver solo los pedidos del usuario autenticado, paginados.
`GET /api/orders/{id}` DEBE devolver 403 si el pedido es de otro usuario (salvo `ADMIN`) y 404 si no
existe.

#### Scenario: Pedido ajeno

- **WHEN** el usuario B pide el pedido de A
- **THEN** recibe 403

### Requirement: Publicación de eventos

Al crear un pedido se DEBE publicar `OrderCreatedEvent` en la misma transacción, con líneas
autocontenidas (producto, cantidad, precio). El evento DEBE persistirse en el outbox antes de
entregarse a los listeners.

#### Scenario: Crash tras commit

- **WHEN** el proceso cae después del commit y antes de entregar el evento
- **THEN** al reiniciar el evento pendiente se puede republicar desde `event_publication`
