---
name: backend-openapi
description: Design and maintain OpenAPI/Swagger docs in this repo (Spring Boot 4.2, springdoc-openapi-starter-webmvc-ui). Use when adding/changing REST endpoints, request/response DTOs, security schemes, error responses, headers (ETag/If-Match), or regenerating/checking the OpenAPI contract.
---

# OpenAPI / Swagger (ShopStack)

## Stack (repo)
- Spring Boot 4.2 + Spring MVC, `springdoc-openapi-starter-webmvc-ui` (see `apps/backend/pom.xml`).
- OpenAPI JSON is the contract source for frontend types: `apps/backend/openapi.json` -> `pnpm --filter frontend gen:api` (`apps/frontend/src/app/core/api/schema.d.ts`, read-only).
- Errors use RFC 9457 `ProblemDetail` via `ApiException` + `GlobalExceptionHandler`.

## Source of truth
- Code + annotations + Bean Validation define the contract; generated OpenAPI must match.
- Do not hand-edit `apps/backend/openapi.json` except via regeneration flow; do not hand-edit generated frontend schema.

## Endpoint documentation rules
- Every controller endpoint has `@Operation` with clear `summary`, specific `description`, and stable `operationId` (camelCase, unique).
- Use `@Tag` per resource/controller group (`Catalog`, `Cart`, `Orders`, `Payments`, `Notifications`).
- Document real HTTP semantics:
  - `201 Created` for creates + `Location` header when resource URI exists.
  - `200/204` as appropriate; do not use `200` for missing resources.
  - `400` malformed/validation, `401` unauthenticated, `403` forbidden, `404` missing, `409` business conflict, `412` stale precondition/version mismatch, `428` missing required precondition (If-Match on versioned mutation).
- Declare responses with `@ApiResponses`/`@ApiResponse`; include error responses that the endpoint actually produces.
- For versioned mutations (`PUT/PATCH/DELETE/POST` command endpoints over versioned state): require `If-Match` (ETag from GET/mutation response), document `412/428`, and expose `ETag` response header.
- For GET of versioned resources, expose `ETag` response header and include `version` in DTO only when it is the same aggregate version source.

## DTO/schema rules
- Expose DTO records, never JPA entities.
- Use Jakarta Validation annotations on request DTOs/command-query records; keep constraints aligned with domain/DB rules.
- Prefer explicit field nullability/requiredness (Java record components + validation + `@Schema(requiredMode=...)` only when needed).
- Use `@Schema` for meaning/examples/constraints when it adds value; avoid noisy redundant docs.
- Use enums/typed values where domain is closed; avoid stringly-typed status fields when enum is practical.
- Time/ids/money: UUIDs as UUID, timestamps as `Instant`/date-time, money as `BigDecimal` with clear semantics.

## Security & parameters
- Public endpoints: no security requirement. Protected endpoints: `@SecurityRequirement(name = "bearer-jwt")` (or the configured scheme name).
- Do not document internal auth principal parameters as client inputs (`@AuthenticationPrincipal`/`Jwt` should be hidden from request schema).
- Document required headers explicitly when part of contract (`If-Match`); avoid exposing transport-only headers.
- Keep path/query/header names consistent with actual Spring binding.

## Error contract (ProblemDetail)
- Problem responses follow RFC 9457 `ProblemDetail` (`type/title/status/detail/instance` + stable custom properties like `code`, `correlationId`, `fieldErrors` when present).
- Reuse the global schema/components where configured; do not invent per-endpoint ad-hoc error shapes.
- Ensure documented status codes match `GlobalExceptionHandler` behavior.

## Contract change workflow (repo)
1. Update backend code + validation + annotations.
2. Update/extend tests (WebMvc for contract/validation/errors, integration/module as needed).
3. Regenerate `apps/backend/openapi.json` (backend integration test / configured flow).
4. Run `pnpm --filter frontend gen:api` and adapt frontend.
5. Run `pnpm verify` (includes OpenAPI drift check).

## Review checklist
`[ ] operationId unique  [ ] summary/description accurate  [ ] responses match behavior  [ ] 400/401/403/404/409/412/428 as applicable  [ ] auth documented  [ ] If-Match/ETag documented for versioned mutations  [ ] no entity leak  [ ] validation reflected  [ ] OpenAPI regenerated  [ ] frontend types regenerated  [ ] pnpm verify`

## Official baseline
- springdoc-openapi (official): https://springdoc.org/
- springdoc FAQ/properties (common config): https://springdoc.org/#properties
- OpenAPI Specification: https://spec.openapis.org/oas/latest.html
- Swagger OpenAPI spec docs: https://swagger.io/specification/

Notes: This skill is tailored to ShopStack’s Spring MVC + RFC 9457 + versioned-mutation conventions. Prefer official springdoc/OpenAPI behavior when in doubt; keep repo conventions (DTO records, ProblemDetail, If-Match/ETag, no entity leaks) non-negotiable.
