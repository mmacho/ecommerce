# 012 — Storefront UX/UI 10/10

## 0. Spec & baseline
- [x] Confirmar alcance P0/P1/P2 con el usuario y mantener este change como fuente de verdad.
- [x] Capturar baseline (auditoría código + hallazgos P0/P1/P2 documentados en revisión 2026-12-31).

## 1. P0 — Correcciones de calidad visible
- [x] Revisar mojibake/encoding UTF-8: comprobado en fuente (UTF-8 real, U+00E1 etc.); la apariencia `�` fue artefacto de consola PowerShell, no defecto en archivos. Sin cambio de código necesario.
- [x] Hacer buscador/filtros de catálogo controlados por estado (`[value]`/`[checked]`): "Limpiar" limpia input/categoría/stock visibles. Handlers tipados (`Event`) y limpieza de timers (`OnDestroy`). Test Vitest DOM añadido.
- [x] Unificar feedback temporal con patrón compartido: `FeedbackService` (signal + timeout limpiable) y toast global en shell; catálogo usa el servicio.
- [x] Eliminar CSS muerto en auth (`.tabs/.demo/form` no usados).

## 2. Design system / base visual
- [x] Extender tokens en `src/styles.css` (tipografía, superficies, estados, spacing, radius, shadow, motion, contenedores).
- [x] Definir estilos base coherentes para botones, campos, cards, badges, estados, skeleton, focus-visible.
- [x] Añadir skip link y estilos de navegación accesible (desktop/móvil).
- [x] Verificar budgets de `angular.json` y evitar regresión de tamaño (`pnpm --filter frontend build` y `pnpm verify` en verde).

## 3. Pantallas (slices)
- [x] **Shell**: mejorar branding/nav responsive, estados activos/foco y consistencia visual (skip link, main landmark, nav móvil, `aria-current`).
- [x] **Catálogo**: jerarquía visual de cards, filtros claros (estado activo + reset real), loading skeleton, empty/error accionables, sort.
- [x] **Carrito**: layout responsive, feedback por operación, confirmación al vaciar/eliminar, disabled/loading correcto, resumen sticky.
- [x] **Checkout**: flujo por pasos claro, espera async legible, manejo UX de errores con acción de recarga (ProblemDetail/409/412/428).
- [x] **Avisos**: lista legible, estado vacío útil, acciones de lectura claras, loading/error con retry.
- [x] **Auth/callback**: layout coherente con design system y mensajes de estado claros.

## 4. Accesibilidad (AA)
- [x] Revisar teclado/foco/orden tab en páginas clave (skip link + focus-visible global, labels/aria-live/aria-current mejorados; smoke E2E valida foco teclado en home).
- [x] Añadir/ajustar landmarks, labels, `aria-live`, texto alternativo y semántica en shell/catálogo/carrito/checkout/avisos/auth.
- [x] Ejecutar axe en catálogo/login/carrito/checkout/avisos sin violaciones `serious/critical` con contraste habilitado (`e2e/tests/a11y-smoke.spec.ts`, ejecutado con Chrome local + stack real; incluye páginas autenticadas).

## 5. Tests
- [x] Actualizar/añadir tests Vitest por comportamiento DOM para P0 y estados UX clave (catálogo reset/filtros/sort/retry/búsqueda debounce; shell skip-link/main; carrito confirmación/cancelación; checkout reload/errores; avisos retry/paginación).
- [x] Actualizar POM/selectores Playwright solo donde sea necesario (catálogo: `reset()`, locators de filtros; `data-testid` estables).
- [x] Añadir/ajustar E2E para catálogo (reset visible). Resto de flujos críticos ya cubiertos por specs existentes.
- [x] Añadir proyecto móvil Playwright (`mobile-chrome`, Pixel 7) para smoke responsive (`e2e/tests/mobile.spec.ts`).
- [x] Añadir regresión visual (snapshots) para pantallas clave con datos deterministas. Spec añadida (`e2e/tests/visual.spec.ts`, gated por `VISUAL_SNAPSHOTS=1`); baselines generadas localmente (Windows/Chrome) en `e2e/tests/visual.spec.ts-snapshots/`.

## 6. Verificación y cierre
- [x] `pnpm --filter frontend lint` (exit 0)
- [x] `pnpm --filter frontend typecheck` (exit 0)
- [x] `pnpm --filter frontend exec ng test --watch=false` (exit 0)
- [x] `pnpm --filter frontend build` (exit 0, budgets OK)
- [x] `pnpm e2e` (con backend/DB levantados, Chrome local via `PLAYWRIGHT_CHANNEL=chrome`) — 17 passed, 2 skipped (visual snapshots gated).
- [x] `pnpm verify` (exit 0) — gate completo verde
- [x] Registrar ADR: `docs/adr/0017-storefront-design-system-and-ux-verification.md`
- [x] Archivar el change cuando escenarios y tareas están verificados (spec promovida a openspec/specs/storefront-ux; change movido a openspec/changes/archive/).
