# ADR 0017 — Design system ligero y verificación UX del storefront

- Estado: Aceptado
- Fecha: 2026-12-31
- Relacionado: `openspec/changes/2026-12-31-012-storefront-ux-10/`, `apps/frontend/src/styles.css`, `apps/frontend/src/app/core/ui/feedback.service.ts`, `e2e/tests/a11y-smoke.spec.ts`, `e2e/playwright.config.ts`

## Contexto

El storefront Angular cumplía funcionalmente, pero su UI/UX era de nivel MVP: tokens visuales mínimos, estados poco consistentes, sin patrón compartido de feedback y verificación a11y/visual insuficiente para un objetivo de calidad “10/10”. Había que mejorar percepción visual, accesibilidad y confianza sin romper contratos ni aumentar complejidad innecesaria.

## Decisión

- **Design system ligero basado en tokens CSS** en `styles.css` (color, superficie, tipografía, spacing, radius, shadow, motion) y reutilización de clases base (`.btn`, `.card`, `.state`, `.badge`, skeleton, toast).
- **Sin librería UI externa**: se mantiene CSS propio + Angular standalone para evitar peso/migración y conservar control del diseño.
- **Feedback global compartido** con `FeedbackService` (signal) renderizado en el shell para mensajes de acción/errores de UI, con timeout limpiable.
- **A11y por defecto**: skip link, landmarks, labels, `aria-live`, foco visible, `aria-current` en navegación, estados de error/carga accesibles.
- **Verificación UX**: Vitest para comportamiento/estados, Playwright E2E para flujos críticos, smoke a11y con axe en páginas clave **sin desactivar contraste**, y proyecto móvil Playwright para smoke responsive. Regresión visual se habilita por snapshots en flujos estables cuando el entorno E2E está disponible.

## Alternativas consideradas

- **Adoptar Material/Tailwind/kit UI completo**: rechazado por coste de migración, riesgo de presupuesto y menor control de identidad visual.
- **Solo ajustes cosméticos aislados por página**: rechazado; no resuelve consistencia ni accesibilidad ni feedback.
- **Mantener el smoke a11y con `color-contrast` desactivado**: rechazado como estado final; solo aceptable temporalmente si hay justificación documentada.

## Consecuencias

- Positivas: UI más coherente y mantenible, mejor accesibilidad base, feedback reutilizable y checks automatizables.
- Compromisos: más disciplina de tokens/consistencia; los snapshots visuales y E2E completo requieren stack real (backend+DB) y control de flakiness.
- Seguimiento: ejecutar `pnpm e2e` con stack real y añadir snapshots visuales baseline en escenarios deterministas antes de archivar el change.
