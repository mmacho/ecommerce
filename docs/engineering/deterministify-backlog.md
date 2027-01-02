# Deterministify backlog (ShopStack)

Living inventory for `workflow-deterministify`. Small batches, exact rules only, red->green, `pnpm verify` green before PR.

## Scope / last pass
- Date: 2026-12-31 (Lote 1 backend, Lote 2 frontend, follow-ups).
- Mode: docs pass + light patterns check (no deep git mining). Backend + frontend.

## Enforced now (deterministic)
- **Modulith/boundaries:** `ShopModularityTests` (`ApplicationModules.verify()`), ArchUnit `domainMustNotAccessWeb`, `webMustNotAccessDomain`.
- **Architecture/structure (ArchUnit):** controllers package-private in `..internal.web..`; no forbidden Lombok on domain (`@Data/@Value/@Builder/@AllArgsConstructor/@EqualsAndHashCode/@ToString`); JPA to-one associations declare `LAZY`.
- **Injection/tx (ArchUnit, PR #51/#54):** no field/method injection (`@Autowired/@Inject`) in production code; no `@Transactional` on `*Handler` in `..application..`; no `@Transactional` on web `*Controller`.
- **Application handlers (ArchUnit, PR #58):** `*CommandHandler/*QueryHandler` live in `..internal.application..` and are `@Component` + `@Validated`.
- **Module listeners (ArchUnit, PR #61):** `@ApplicationModuleListener` methods only in `..internal.listener..` and not `@Transactional`; `*Listener` classes in `..internal.listener..` are `@Component`.
- **Java quality gate:** Spotless + Spring Java Format, Checkstyle, PMD (incl. `AvoidPrintStackTrace`, `SystemPrintln`), SpotBugs/FindSecBugs, JaCoCo, surefire/failsafe, `pnpm verify`.
- **Frontend (ESLint/TS):** `strict` TS + `@typescript-eslint/no-explicit-any:error`, `no-console:error` (allows `warn/error`), Angular ESLint; `core/shared` cannot import `features` (PR #53).
- **Contracts/drift/scripts:** OpenAPI drift check, frontend prod apiBaseUrl guard, agentic skills/config smoke checks.

## Convertible next (exact, high value)
1. `@Entity` / `@Table` only in `..internal.domain..` (survey expected baseline 0; confirm `@EntityGraph/@EntityListeners` false positives only).
2. Remove single prod `@Value` (`SecurityConfig`) -> typed `@ConfigurationProperties`; then add “no `@Value` in production code” rule.
3. Spring Data repositories only in `..internal.domain..` (+ naming/location consistency) if survey is 100%.
4. Controllers only in `..internal.web..` and suffix `*Controller` (verify no exceptions).
5. `@ConfigurationProperties` classes/records in config packages (consistency survey).

## Convertible with care (confirm 100% first)
- `@Service` = application use case only (distinguish technical services/adapters; survey needed).
- Stronger “no JPA entity leak to web” beyond `webMustNotAccessDomain` (fine-grained rule).
- Frontend cross-feature import boundaries (`features/*` must not import other features) — awkward with built-in ESLint.

## Not automatable / keep as doc or tests
- BOLA/IDOR semantics, idempotency behavior, use-case naming/quality, domain design judgment.
- `data-testid` discipline and UI a11y semantics (partially lintable only).
- Security scenario coverage per endpoint (tests/review, not static lint).

## Evidence rule
For each new rule: record red (real violation) + green (`pnpm verify` exit 0) in PR body. No gate weakening. No heuristic rules.
