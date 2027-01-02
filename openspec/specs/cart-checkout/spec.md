# cart-checkout Specification

## Purpose

TBD - created by archiving change 2027-01-02-014-behavior-harness-cart-checkout. Update Purpose after archive.

## Requirements

### Requirement: Cart mutation preconditions are enforced as an independent oracle
Versioned cart mutations (change quantity, remove item, clear as applicable) MUST require a valid `If-Match` ETag derived from the current cart version.

#### Scenario: Missing If-Match is rejected
- **WHEN** an authenticated user mutates a cart item without `If-Match`
- **THEN** the API responds 428 ProblemDetail
- **AND** the cart is not modified

#### Scenario: Malformed If-Match is rejected
- **WHEN** an authenticated user mutates a cart item with a malformed `If-Match`
- **THEN** the API responds 400 ProblemDetail
- **AND** the cart is not modified

#### Scenario: Stale If-Match is rejected
- **WHEN** an authenticated user mutates a cart item with a stale `If-Match`
- **THEN** the API responds 412 ProblemDetail
- **AND** the latest cart version remains unchanged

### Requirement: Cart behavior is verifiable by real-chain integration tests
Critical cart behavior MUST be covered by an HTTP integration test against the real application stack (JWT + Spring Security filter chain + persistence/Testcontainers).

#### Scenario: Authenticated cart flow exposes ETag and enforces version
- **WHEN** an authenticated user reads/creates cart state and mutates items with the returned ETag
- **THEN** responses include the expected status/body/ETag
- **AND** negative precondition cases return the contract error codes above

#### Scenario: Cart data is isolated per authenticated user
- **WHEN** user A has cart items and user B reads their cart
- **THEN** user B receives only their own cart (no data from A)

### Requirement: Checkout idempotency/oracle negatives are explicit
Checkout creation MUST reject missing idempotency key and conflicting key reuse.

#### Scenario: Missing idempotency key
- **WHEN** an authenticated user places an order without `Idempotency-Key`
- **THEN** the API responds 400 ProblemDetail

#### Scenario: Same key reused by another user
- **WHEN** user B reuses an idempotency key already used by user A
- **THEN** the API responds 409
- **AND** no order/stock side effect is applied for user B
