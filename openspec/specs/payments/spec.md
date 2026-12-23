# payments Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Payment intent idempotente

`PaymentApi.createIntent` DEBE persistir un `payment_intent` con `idempotencyKey` única. Con la
misma clave DEBE devolver el intent existente, sin crear otro ni alterar su estado. El importe
DEBE ser positivo.

#### Scenario: Doble creación

- **WHEN** se llama dos veces con la misma clave
- **THEN** existe un único intent
- **AND** ambas respuestas tienen el mismo `id`

#### Scenario: Importe inválido

- **WHEN** el importe es 0 o negativo
- **THEN** recibe 400 y no se persiste nada

### Requirement: Pasarela sandbox determinista

La simulación DEBE producir uno de tres resultados modelados con una interfaz sellada:
`Approved`, `Declined` o `GatewayError`. El escenario explícito (`APPROVED`, `DECLINED`,
`TIMEOUT`) DEBE prevalecer; sin escenario, el número de tarjeta decide (terminación `0002`
rechaza, `0003` simula timeout, el resto aprueba). El número DEBE tener 13-19 dígitos y pasar Luhn.

#### Scenario: Aprobado

- **WHEN** se simula `APPROVED` con una tarjeta válida
- **THEN** el intent pasa a `SUCCEEDED`
- **AND** se publica `PaymentSucceededEvent`

#### Scenario: Fondos insuficientes

- **WHEN** se simula `DECLINED`
- **THEN** el intent pasa a `FAILED` con motivo "Insufficient funds"
- **AND** se publica `PaymentFailedEvent`

#### Scenario: Timeout de red

- **WHEN** se simula `TIMEOUT`
- **THEN** el intent pasa a `FAILED`
- **AND** el motivo del pedido contiene `GATEWAY_ERROR`

#### Scenario: Tarjeta inválida

- **WHEN** el número no pasa Luhn
- **THEN** recibe 400 y el intent no cambia

### Requirement: Propiedad del pago

`GET /api/payments/{id}` y `POST /api/payments/{id}/simulate` DEBEN exigir JWT. El dueño del intent
(o un `ADMIN`) DEBE ser el único autorizado; otro usuario DEBE recibir 403.

#### Scenario: Otro usuario simula mi pago

- **WHEN** el usuario B opera el intent de A
- **THEN** recibe 403 y el estado no cambia

### Requirement: Eventos exactamente una vez por transición terminal

Un intent en estado final DEBE ignorar nuevas simulaciones o callbacks: no se DEBE volver a
publicar el evento. La transición y la publicación DEBEN ocurrir en la misma transacción.

#### Scenario: Doble clic en "Pagar"

- **WHEN** se simula dos veces el mismo intent
- **THEN** solo existe una transición a `SUCCEEDED`
- **AND** el outbox contiene un único `PaymentSucceededEvent`

### Requirement: Webhook simulado

`POST /api/payments/webhook` DEBE aceptar un callback sin JWT de usuario, pero con el header
`X-Webhook-Secret`, comparado en tiempo constante. Un secreto incorrecto DEBE devolver 403.

#### Scenario: Secreto incorrecto

- **WHEN** el header no coincide
- **THEN** recibe 403 y el intent no cambia

#### Scenario: Callback válido

- **WHEN** el secreto es correcto y el estado es `SUCCEEDED`
- **THEN** el intent se resuelve como aprobado
- **AND** se publica el evento correspondiente
