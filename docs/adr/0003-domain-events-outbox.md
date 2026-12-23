# ADR 0003 · Eventos de dominio con Transactional Outbox

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `event_publication`, `OrderCreatedEvent`, `PaymentSucceededEvent`

## Contexto

Tras pagar o crear un pedido hay efectos secundarios (actualizar stock, avisar al usuario). Si se
hacen en la misma transacción, un fallo del email tumba el pedido. Si se hacen con eventos en
memoria, un crash entre el commit y la entrega pierde el evento.

## Decisión

Publicar eventos con `ApplicationEventPublisher` dentro de la transacción de negocio y usar el
**Event Publication Registry** de Spring Modulith (starter JPA) como outbox: el evento se guarda
en `event_publication` junto al cambio de estado. Los consumidores usan
`@ApplicationModuleListener` (async, transacción nueva) y son **idempotentes**.

## Alternativas consideradas

- **Llamada directa entre servicios**: rechazada. Acopla módulos, agranda la transacción y arrastra
  fallos no críticos al caso de uso principal.
- **Eventos en memoria (`@EventListener`)**: rechazados como mecanismo principal. Rápidos, pero sin
  durabilidad; válidos para notificaciones no críticas.
- **Kafka/Outbox externo**: rechazado por infraestructura. El registry da la misma semántica de
  outbox en la misma base de datos para este alcance.

## Consecuencias

- Positivas: entrega al menos una vez, recuperación tras reinicio, productor y consumidor
  desacoplados, trazabilidad en tabla.
- Compromisos: **at-least-once** implica deduplicación en consumidores (`orders` por estado,
  `notifications` por `(order_id, type)`); la tabla necesita housekeeping (purga de completados).
- Los tests deben esperar el efecto asíncrono (Awaitility), no asumir inmediatez.

## Qué debe saber defender el estudiante

Por qué "publicar después del commit" es un antipatrón sin outbox, qué significa exactamente
at-least-once y cómo se diseña un consumidor idempotente. Diferencia entre evento de dominio,
comando y mensaje de integración.
