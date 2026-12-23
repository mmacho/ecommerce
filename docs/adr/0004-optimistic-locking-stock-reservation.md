# ADR 0004 · Reserva de stock al crear el pedido y bloqueo optimista

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `Product#reserve`, `OrderService#placeOrder`, `OrdersFlowTests`

## Contexto

Dos clientes pueden intentar comprar la última unidad a la vez. Descontar stock solo al confirmar
el pago permite que ambos paguen. Descontarlo sin compensación deja stock fantasma si el pago
falla.

## Decisión

1. Al crear el pedido se **reserva** stock (`Product.reserve`) dentro de la misma transacción.
2. `Product` y `Order` llevan `@Version`: la segunda transacción que intenta escribir la misma fila
   falla con bloqueo optimista, y la transacción entera se revierte.
3. Si el pago falla, un listener idempotente libera la reserva. Si se cancela, igual. Si el pago
   triunfa, la reserva queda vendida.

## Alternativas consideradas

- **Descontar solo al pagar**: rechazada por sobreventa clásica.
- **Reservar sin compensar**: rechazada por stock fantasma.
- **Bloqueo pesimista (`SELECT ... FOR UPDATE`)**: válido y a veces mejor para alta contención,
  pero serializa y puede provocar deadlocks; el objetivo didáctico es `@Version` y el conflicto 409.
- **Caducidad de reservas con job**: buena idea de producción, fuera del MVP.

## Consecuencias

- Positivas: no hay doble venta; el test concurrente exige exactamente un 201 y un 409; el stock
  del pago rechazado vuelve exactamente a su valor.
- Compromisos: stock retenido mientras el usuario paga; si abandona, queda retenido hasta cancelar.
  Un sistema real añadiría TTL y un job de liberación. También hay una carrera pago/cancelación:
  si el pago triunfa justo cuando el usuario cancela, el dinero podría capturarse y el pedido
  cancelarse. Se documenta como limitación consciente (haría falta autorización/captura en la
  pasarela real).

## Qué debe saber defender el estudiante

Qué es un conflicto de bloqueo optimista, por qué se hace `flush()` dentro del servicio, por qué no
se reintenta dentro de la misma transacción y cómo se diseña una transacción de compensación
idempotente.
