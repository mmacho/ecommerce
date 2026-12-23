# ADR 0008 · Estrategia de testing por niveles

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `src/test/java`, `apps/frontend/src/**/*.spec.ts`, `e2e/tests`

## Contexto

Un e-commerce tiene reglas de negocio transaccionales, un contrato HTTP, una UI reactiva y flujos
completos. Un solo nivel de tests no demuestra todo sin ser lento o frágil.

## Decisión

| Nivel | Herramienta | Objetivo |
| --- | --- | --- |
| Arquitectura | `ApplicationModules.verify()` | límites y ciclos |
| Módulo | `@ApplicationModuleTest` + Testcontainers | catálogo y persistencia real |
| Integración | `@SpringBootTest(RANDOM_PORT)` + PostgreSQL | idempotencia, eventos, compensación, concurrencia |
| Contrato | snapshot OpenAPI + drift check | API ↔ cliente |
| Frontend | Vitest + lint + typecheck + build | componentes y presupuestos |
| E2E | Playwright (POM) | recorridos de usuario reales |

Reglas: nada de H2; un contenedor PostgreSQL por JVM; aserciones asíncronas con Awaitility;
E2E con datos únicos y workers=1 cuando se comparte BD.

## Alternativas consideradas

- **Solo E2E**: rechazado. Lentos y difíciles de depurar; no localizan el fallo.
- **Solo unitarios con mocks**: rechazado. No prueban transacciones, bloqueo optimista ni outbox.
- **H2 para velocidad**: rechazado (ver ADR-0005).
- **Cypress en lugar de Playwright**: viable; Playwright ofrece multi-navegador, traces y mejor
  paralelización, y es el estándar elegido.

## Consecuencias

- Positivas: cada nivel responde a una pregunta distinta; los fallos se localizan rápido.
- Compromisos: Docker es requisito; la suite completa tarda minutos. Por eso CI filtra por rutas y
  se puede ejecutar el nivel estrecho durante el desarrollo.
- Un test E2E que falla de forma intermitente es un bug del test o del sistema: se investiga, no se
  marca como flaky.

## Fronteras de herramientas (no son alternativas)

| Herramienta | Qué sustituye | Cuándo usarla en este repo |
| --- | --- | --- |
| `MockMvc` | nada: ejercita el stack MVC sin servidor real | slices de controller, validación, seguridad y serialización |
| `HttpClient` + `@SpringBootTest` | nada: caja negra real | flujos completos con PostgreSQL, eventos y concurrencia |
| **WireMock** | un servicio HTTP externo | cuando haya una pasarela/API saliente que pueda dar 5xx, latencia o timeouts |
| `MockRestServiceServer` | un `RestClient`/`RestTemplate` concreto | tests ligeros y acoplados al cliente Spring |

WireMock no se usa en el MVP porque no existe ninguna dependencia HTTP saliente: el sandbox de
pagos es un simulador sellado en proceso y el correo sale por SMTP. Si se sustituye por Stripe u
otro proveedor real, WireMock sería la herramienta para probar el cliente HTTP (timeouts, 5xx,
reintentos, cuerpos malformados) sin depender de la red ni del proveedor.

## Qué debe saber defender el estudiante

La pirámide pragmática: por qué el test de arquitectura es el más barato y valioso, por qué no se
mockea la base de datos, y qué garantiza un E2E que ningún test unitario puede garantizar.
