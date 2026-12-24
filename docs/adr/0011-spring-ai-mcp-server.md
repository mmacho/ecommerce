# ADR 0011 · MCP server (Spring AI) read-only y fail-closed

- Estado: Aceptado
- Fecha: 2026-12-24
- Relacionado: `openspec/changes/2026-12-24-002-harness/tasks.md`, `apps/backend/src/main/java/com/shopstack/catalog/internal/mcp/`, `apps/backend/src/main/java/com/shopstack/identity/internal/config/SecurityConfig.java`

## Contexto

El change 002 dejó como tarea opcional exponer un MCP de Spring AI para la aplicación. El backend
ya tiene una superficie HTTP protegida por JWT stateless y módulos Spring Modulith con límites
ejecutables. Añadir MCP introduce una nueva superficie invocable por agentes.

## Decisión

- Integrar **Spring AI 2.1.1** (`spring-ai-bom` + `spring-ai-starter-mcp-server-webmvc`) por
  compatibilidad verificada con Spring Boot 4.2.1 / Java 25.
- Exponer un **MCP server Streamable HTTP** (`/mcp`) con herramientas **read-only** iniciales del
  catálogo (`searchProducts`, `getProductDetails`).
- **Fail-closed**: `shopstack.mcp.enabled=false` por defecto; `spring.ai.mcp.server.enabled` ligado
  a la misma propiedad.
- **Seguridad**: cuando está habilitado, `/mcp` requiere autenticación JWT (`authenticated()`), no
  es público. CSRF sigue deshabilitado por tratarse de API stateless.
- **Límites de módulo**: las tools viven en `catalog.internal.mcp` y delegan en
  `CatalogService`; devuelven DTOs/records, nunca entidades JPA.
- **Sin mutaciones**: no se exponen tools de cart/orders/payments/identity.

## Alternativas consideradas

- **Habilitado por defecto**: rechazado; amplia superficie por accidente y contradice fail-closed.
- **MCP público en local**: rechazado; fácil de filtrar por error a otros entornos.
- **MCP server stdio**: rechazado; no encaja con la app web desplegada.
- **Nuevo módulo Modulith `mcp`**: diferido; el MVP solo usa catálogo y se implementa dentro del
  módulo catalog para evitar ampliar la API pública sin necesidad.
- **Exponer mutaciones**: rechazado en MVP por riesgo de seguridad y falta de idempotencia/confirmación.

## Consecuencias

- Positivas: agentes pueden consultar catálogo por MCP con una superficie mínima y autenticada;
  el feature flag permite activarlo solo donde se pruebe.
- Compromisos: la cobertura del starter MCP baja la cobertura global (se compensa con tests);
  el protocolo MCP y Spring AI evolucionan rápido, por lo que el BOM debe actualizarse con cuidado.
- La configuración por defecto no expone herramientas MCP; para uso local se habilita explícitamente.