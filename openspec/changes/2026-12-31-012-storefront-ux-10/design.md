# Design — Storefront UX/UI 10/10

## Context

ShopStack frontend es Angular 22 standalone + signals + zoneless + `httpResource`, con estilos globales en `src/styles.css` y CSS por feature. El backend expone errores RFC 9457 y mutaciones versionadas (`If-Match`). La auditoría detectó deuda visual/UX y algunos defectos de calidad (mojibake, reset de búsqueda no visible, a11y smoke parcial).

Restricciones: no romper contrato OpenAPI, no tocar backend/DB, respetar budgets (`angular.json`), mantener `pnpm verify` verde, no introducir dependencias UI pesadas innecesarias.

## Decision

Aplicar un uplift incremental por slices, guiado por spec, con un **design system ligero basado en tokens** (CSS custom properties + utilidades/clases existentes) y mejoras de interacción/accesibilidad medibles.

### 1) Design system (fundación)
- Extender `:root` en `styles.css` con tokens semánticos (superficies, texto, brand/accent, estados success/warn/error/info, spacing, radius, shadow, motion, container widths).
- Definir tipografía con personalidad (display para headings, sans legible para UI) cargada de forma responsable; fallback de sistema. No añadir librería de componentes.
- Normalizar componentes base ya usados: `.btn`, `.card`, `.state`, `.badge`, `.page-head`, campos de formulario, toast/alert, skeleton.
- Añadir `prefers-reduced-motion` y estados `:focus-visible` consistentes.

### 2) P0 correcciones
- Corregir encoding UTF-8 en templates/strings visibles (fuente en UTF-8 real).
- Hacer el buscador de catálogo controlado por estado (valor visible = `search()`), de modo que “Limpiar” limpie DOM y estado.
- Gestionar feedback temporal (toast) con limpieza de timer/estado para evitar solapamientos.

### 3) UX por pantalla (slices)
- **Shell**: branding más claro, nav responsive (mobile-friendly), skip link a contenido, estado activo/foco accesible, badge legible.
- **Catálogo**: hero/cabecera de sección, filtros con estado activo y reset fiable, cards con jerarquía (imagen/placeholder, categoría, precio, stock, CTA), skeleton, empty/error con CTA.
- **Carrito**: líneas legibles en móvil, feedback por operación, confirmación al vaciar, totales claros, disabled/loading por acción.
- **Checkout**: pasos visuales (resumen → pedido → pago → resultado), estados de espera de evento asíncrono comprensibles, mensajes de error/409/412/428 manejados con acción.
- **Avisos**: mejor jerarquía, acciones de lectura, empty state útil.
- **Auth/callback**: layout coherente, estados claros, sin CSS muerto.

### 4) Accesibilidad y calidad
- Axe sin violaciones `serious/critical` en páginas clave (catálogo, carrito, checkout, avisos, login) con contraste habilitado.
- Teclado: foco visible, orden lógico, skip link, controles alcanzables.
- Pruebas: Vitest orientadas a comportamiento DOM; Playwright POM para flujos críticos + smoke a11y; proyecto móvil; snapshots visuales para pantallas clave/estados (solo donde estabilice valor).

## Alternatives considered

- **Adoptar librería UI completa (Material/Tailwind/otro kit)**: descartado por coste de migración, riesgo de bundle y pérdida de identidad para este alcance. Se mantiene CSS propio con tokens.
- **Reescritura total de páginas**: descartado por riesgo alto. Se elige uplift incremental por slices verificables.
- **Solo “maquillaje” CSS sin estados/contrato de interacción**: descartado; no resuelve P0 ni accesibilidad ni calidad percibida real.

## Trade-offs

- Más CSS/tokens y casos de test aumentan mantenimiento, pero reducen regresiones y elevan consistencia.
- Visual snapshots aportan seguridad visual pero pueden ser frágiles; se limitarán a pantallas estables con datos deterministas.
- Tipografía custom mejora marca pero añade peso; se limitará a pocos cortes y con fallback.

## Failure modes / mitigations

- **Regresión funcional por refactor visual** → slices pequeños + tests existentes + nuevos tests por escenario.
- **Aumento de bundle** → vigilar budgets y evitar librerías/imágenes pesadas.
- **Flaky visual/E2E** → datos deterministas, selectores `data-testid`, snapshots estables, serial workers.
- **A11y incompleta** → checklist + axe en páginas clave + revisión manual teclado.

## Observability / verification

- Verificación local/CI: `pnpm --filter frontend lint/typecheck/test:coverage/build`, `pnpm e2e` (cuando aplique), `pnpm verify` verde.
- Evidencia: capturas/snapshots antes-después (en PR/cambio) y reporte axe sin serios/críticos.
- Métricas de éxito: 0 mojibake, 0 violaciones axe serias/críticas en páginas clave, budgets dentro de límite, flujos críticos E2E verdes.

## ADR

Si durante la implementación se fija una decisión duradera (sistema de tokens/componentes, estrategia visual regression, patrón de toasts/estado UI compartido), registrar ADR en `docs/adr/`.
