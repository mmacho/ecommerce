# 012 — Storefront UX/UI 10/10 (Angular)

## Why

La auditoría frontend (2026-12-31) confirma una base técnica sólida (Angular 22 standalone, signals, `httpResource`, zoneless, rutas lazy, tests Vitest/Playwright), pero una UX/UI visual de nivel MVP (~6/10). El objetivo es elevar la experiencia a un nivel sobresaliente (10/10) sin romper contratos, seguridad ni arquitectura modular.

Hallazgos disparadores (P0/P1):
- Mojibake en textos de UI (codificación UTF-8 rota en templates), que degrada la calidad percibida.
- Inconsistencias de estado visible (p. ej. el buscador de catálogo no se limpia visualmente al resetear filtros).
- Sistema visual mínimo (tokens/tipografía/componentes/estados) insuficiente para una tienda “premium”.
- Brechas de accesibilidad/validación UX (a11y smoke limitado, contraste desactivado en axe, sin cobertura mobile/visual regression).
- Patrones de e-commerce incompletos (jerarquía de producto, feedback de acciones, empty/loading states, checkout más guiado).

## What Changes

- **P0 calidad visible:** corregir encoding UTF-8 de textos UI; arreglar binding/reset del buscador y feedback de acciones (toast/estados) sin glitches.
- **Design system frontend:** definir tokens y patrones reutilizables (tipografía, color, spacing, radius, sombras, motion, estados) sobre `styles.css` + estilos de feature, manteniendo presupuesto de bundle.
- **Catálogo premium:** mejorar jerarquía visual de cards, filtros (chips/estado activo/orden/limpieza coherente), skeleton/loading, empty/error states accionables, responsive.
- **Carrito/checkout/avisos/auth:** pulir layout, feedback por acción, estados de carga/éxito/error/conflicto (401/403/412/428), confirmaciones destructivas, progreso de checkout y legibilidad.
- **Accesibilidad AA:** navegación teclado/foco visible, landmarks/labels/live regions, contraste validado, skip link/nav móvil, sin violaciones axe serias/críticas en páginas clave.
- **Testing UX:** ampliar Vitest (comportamiento DOM), Playwright E2E + a11y (sin desactivar contraste salvo justificación documentada) + proyecto móvil + regresión visual en pantallas clave.
- **Documentación/spec:** actualizar tareas y evidencia; ADR solo si se introduce una decisión de diseño/arquitectura duradera (p. ej. sistema de tokens/componentes visuales o estrategia de visual regression).

## Capabilities

- `storefront-ux`: experiencia visual, interacción, accesibilidad y calidad verificable del storefront Angular.

## Impact

- **Frontend (`apps/frontend`)**: `src/styles.css`, `app.ts/html/css`, features `catalog/cart/checkout/notifications/auth`, `core` stores/servicios solo cuando haga falta para estado UX (loading/error/optimistic), tests `*.spec.ts`.
- **E2E (`e2e`)**: page objects/specs a11y y flujos críticos; posible configuración Playwright para mobile/visual snapshots.
- **Contrato/API**: sin cambios previstos. No se modifica `schema.d.ts` ni OpenAPI.
- **Backend/DB**: sin cambios.
- **Riesgo**: regresión visual/funcional y aumento de bundle/CSS. Mitigación: slices pequeños, tests por escenario, budgets y `pnpm verify`.

## Out of scope

- Rediseño de backend, nuevas capacidades de dominio o cambios de contrato API.
- Nuevo framework CSS/UI externo o reescritura completa a otra librería de componentes.
- Internacionalización completa (i18n) más allá de corregir textos existentes en español.
- Funcionalidades nuevas de negocio (wishlist, reviews, pasarela real, búsqueda semántica) salvo las necesarias para cumplir escenarios UX definidos.
