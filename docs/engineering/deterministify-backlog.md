# Deterministify backlog (ShopStack)

Living inventory for `workflow-deterministify`. Small batches, exact rules only, red->green, `pnpm verify` green before PR.

## Scope / last pass
- Date: 2026-12-31 (Lote 1 backend, Lote 2 frontend, follow-ups).
- Mode: docs pass + light patterns check (no deep git mining). Backend + frontend.

## Enforced now (deterministic)
- **Modulith/boundaries:** `ShopModularityTests` (`ApplicationModules.verify()`), ArchUnit `domainMustNotAccessWeb`, `webMustNotAccessDomain`.
- **Architecture/structure (ArchUnit):** controllers package-private in `..internal.web..`; no forbidden Lombok on domain (`@Data/@Value/@Builder/@AllArgsConstructor/@EqualsAndHashCode/@ToString`); JPA to-one associations declare `LAZY`.
- **Injection/tx/config (ArchUnit, PR #51/#54/#66):** no field/method injection (`@Autowired/@Inject`) in production code; no `@Transactional` on `*Handler` in `..application..`; no `@Transactional` on web `*Controller`; no `@Value` in production code (use typed `@ConfigurationProperties`).
- **Application handlers (ArchUnit, PR #58):** `*CommandHandler/*QueryHandler` live in `..internal.application..` and are `@Component` + `@Validated`.
- **Module listeners (ArchUnit, PR #61):** `@ApplicationModuleListener` methods only in `..internal.listener..` and not `@Transactional`; `*Listener` classes in `..internal.listener..` are `@Component`.
- **Domain/persistence location (ArchUnit, PR #64/#67):** `@Entity` / `@Table` only in `..internal.domain..`; Spring Data repositories only in `..internal.domain..` and named `*Repository`.
- **Web adapters (ArchUnit, PR #68):** `@RestController` classes only in `..internal.web..` and named `*Controller` (`@RestControllerAdvice` excluded).
- **Java quality gate:** Spotless + Spring Java Format, Checkstyle, PMD (incl. `AvoidPrintStackTrace`, `SystemPrintln`), SpotBugs/FindSecBugs, JaCoCo, surefire/failsafe, `pnpm verify`.
- **Frontend (ESLint/TS):** `strict` TS + `@typescript-eslint/no-explicit-any:error`, `no-console:error` (allows `warn/error`), Angular ESLint; `core/shared` cannot import `features` (PR #53).
- **Contracts/drift/scripts:** OpenAPI drift check, frontend prod apiBaseUrl guard, agentic skills/config smoke checks.

## Convertible next (exact, high value)
- (none pending from the initial high-value list; pick next by survey)

## Convertible with care (confirm 100% first)
- `@Service` = application use case only (distinguish technical services/adapters; survey needed).
- Stronger “no JPA entity leak to web” beyond `webMustNotAccessDomain` (fine-grained rule).
- Frontend cross-feature import boundaries (`features/*` must not import other features) — awkward with built-in ESLint.

## Skipped / decision pending
- `@ConfigurationProperties` must reside in config package: **skipped for now** (not 100%). 7 in `..internal.config..` but 2 shared props in `com.shopstack.shared.web` (`RateLimitProperties`, `WebProperties`). Revisit if those are moved or rule is intentionally widened.

## Not automatable / keep as doc or tests
- BOLA/IDOR semantics, idempotency behavior, use-case naming/quality, domain design judgment.
- `data-testid` discipline and UI a11y semantics (partially lintable only).
- Security scenario coverage per endpoint (tests/review, not static lint).

## Evidence rule
For each new rule: record red (real violation) + green (`pnpm verify` exit 0) in PR body. No gate weakening. No heuristic rules.
