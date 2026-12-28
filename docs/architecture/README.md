# ShopStack - Architecture (one-page)

Source of truth: code + OpenSpec (`openspec/`) + ADRs (`docs/adr/`). Diagrams must reflect real module boundaries/events, not AI guesses.

## Modular monolith (Spring Modulith)

- Modules: `auth`, `catalog`, `cart`, `order`, `payment`, `notification` (+ `shared` OpenModule).
- Boundary rule: cross-module access only via `api/` or `events/`; `internal/` never imported across modules.
- Verification: `ApplicationModules.verify()` (ArchUnit/Spring Modulith) in backend tests.

### Module diagram (generated from Spring Modulith docs)

- Source: `docs/architecture/modules.puml` (copied from `apps/backend/target/spring-modulith-docs/components.puml`)
- Render: `docs/architecture/modules.svg`

![ShopStack modules](./modules.svg)

## Main flow (checkout / payment / notification)

1. `cart` builds checkout snapshot (price snapshot + stock validation).
2. `order` creates order (`PENDING_PAYMENT`) and publishes `OrderCreatedEvent`.
3. `payment` simulates capture/decline and publishes `PaymentSucceededEvent` or `PaymentFailedEvent`.
4. `order` listens (`OrderPaymentEventsListener`, idempotent) and moves order to `PAID` or `PAYMENT_FAILED`.
5. `notification` listens (`NotificationListener`, idempotent) and creates user notifications for order/payment result.

All cross-module side effects go through domain events + transactional event publication (outbox).

### Event flow diagram

- Source of truth: event records/listeners in code (`orders.events`, `payments.events`, listeners in `orders`/`notifications`).
- Render: `docs/architecture/checkout-event-flow.svg`

![ShopStack checkout event flow](./checkout-event-flow.svg)

## Diagram tooling (agentic)

- Primary boundary source: Spring Modulith generated docs (`components.puml`, module docs).
- Optional visualization/one-page summaries: **Archify** skill (`tt-a1i/archify`, Apache-2.0) when useful for onboarding/reviews.
- Rule: regenerate/update diagrams when module boundaries or event flows change; commit rendered SVG/PNG used in README/portfolio.
