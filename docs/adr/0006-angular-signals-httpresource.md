# ADR 0006 · Angular standalone con Signals, httpResource y Signal Forms

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `apps/frontend/src/app`

## Contexto

El frontend debe ser idiomático en Angular 22 y enseñar el modelo moderno: componentes
standalone, estado reactivo y detección de cambios eficiente, sin Zone.js si es posible.

## Decisión

- Componentes **standalone** y `ChangeDetectionStrategy.OnPush` siempre.
- Estado con **signals** (`signal`, `computed`); `effect` solo para efectos externos.
- Lecturas reactivas con **`httpResource`** (catálogo, avisos) y escrituras con `HttpClient`
  dentro de servicios.
- Formularios con **Signal Forms** (`form`, `FormField`, `required`, `email`, `submit`).
- Rutas lazy por feature y presupuestos estrictos de bundle.

## Alternativas consideradas

- **RxJS puro**: válido y aún presente en servicios, pero el modelo pedido es signals; mezclar sin
  criterio confunde al estudiante.
- **NgModules**: rechazado, obsoleto en Angular moderno.
- **Reactive Forms clásicos**: necesarios en código legacy; se documenta Signal Forms como opción
  nueva.
- **NgRx**: sobredimensionado para el estado del MVP; signals + servicios bastan.

## Consecuencias

- Positivas: menos boilerplate, detección de cambios predecible, tipos estrictos, bundle pequeño.
- Compromisos: Signal Forms y `httpResource` son APIs jóvenes; hay que contrastar la versión exacta
  con el MCP de Angular y la documentación oficial, y fijar versiones.
- Los tests de componentes con zoneless requieren `fixture.whenStable()` en vez de ticks.

## Qué debe saber defender el estudiante

Diferencia entre `signal`, `computed`, `effect` y `resource`; por qué OnPush + signals reduce
trabajo de detección de cambios; cuándo un formulario reactivo clásico sigue teniendo sentido.
