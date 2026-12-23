# ADR 0002 · Monolito modular con Spring Modulith

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `apps/backend/src/main/java/com/shopstack`, `ShopModularityTests`

## Contexto

Queremos aprender límites reales entre capacidades (catálogo, carrito, pedidos, pagos, avisos,
identidad) sin pagar el coste operativo de microservicios, y sin terminar con un "big ball of mud".

## Decisión

Un único proceso Spring Boot 4 organizado en módulos de **Spring Modulith 2**. Cada módulo
expone únicamente `api/` y `events/` (interfaces nombradas) y esconde `internal/`. La suite
ejecuta `ApplicationModules.verify()`: falla el build si hay ciclos o accesos a lo interno.

## Alternativas consideradas

- **Microservicios**: rechazado para este alcance. Siete servicios, siete despliegues, sagas,
  observabilidad distribuida... demasiado ruido para aprender lo importante. La migración futura
  es posible porque ya hay contratos y eventos.
- **Paquetes por capas** (`controller`, `service`, `repository` globales): rechazado. No expresa
  límites de negocio y permite acoplamientos invisibles.
- **Módulos sin verificación**: rechazado. Los límites que no se comprueban se erosionan en semanas.

## Consecuencias

- Positivas: transacciones locales, tests rápidos, un solo despliegue, arquitectura verificada.
- Compromisos: no se escala cada módulo por separado; el monolito debe mantenerse disciplinado.
- El verificador es el "arquitecto automático": el estudiante discute con bytecode, no con opiniones.

## Qué debe saber defender el estudiante

La diferencia entre *modularidad lógica* (paquetes) y *modularidad verificada* (reglas ejecutables).
Por qué eventos y APIs públicas permiten una futura extracción a servicios sin reescribir el
dominio.
