# Spec — security-agentic-review

## ADDED Requirements

### Requirement: Procedimiento OWASP pineado
El proyecto DEBE definir OWASP Secure Agent Playbook como fuente de referencia para revisiones agénticas de seguridad, pineada a un commit SHA upstream específico (y versión/tag cuando exista). La referencia DEBE quedar registrada en la skill/reporte para que la revisión sea reproducible.

#### Scenario: La revisión registra la versión del playbook
- **WHEN** un agente ejecuta una revisión OWASP de seguridad para ShopStack
- **THEN** el reporte resultante registra el commit SHA upstream del playbook y el/los play(s) usados

### Requirement: Skills de revisión acotadas al repo
El proyecto DEBE proporcionar skills nativas de ShopStack que envuelvan plays OWASP seleccionados con contexto del repositorio (reglas AGENTS, límites de módulos, restricciones auth/MCP, contrato API/OpenAPI y formato de reporte). Los agentes DEBEN usar la skill wrapper correspondiente cuando la tarea sea una revisión de seguridad OWASP.

#### Scenario: La revisión API usa el wrapper de ShopStack
- **WHEN** un agente recibe la tarea de revisar seguridad de la API backend
- **THEN** usa la skill wrapper de seguridad API de ShopStack, que aplica el play OWASP de API dentro del alcance y las restricciones del repo declarados

### Requirement: Hallazgos basados en evidencia
Cada hallazgo de seguridad reportado DEBE incluir severidad, referencia OWASP, CWE (cuando aplique), ubicación (`file:line` o endpoint), evidencia, impacto, remediación y confianza. Los hallazgos sin evidencia concreta NO DEBEN reportarse como confirmados.

#### Scenario: Una sospecha sin evidencia no se confirma
- **WHEN** el agente sospecha un problema pero no puede aportar evidencia concreta en código/configuración/comportamiento
- **THEN** el reporte lo marca como hipótesis/pendiente de verificación o lo omite como hallazgo confirmado

### Requirement: Artefacto de revisión reproducible
Cada revisión agéntica de seguridad DEBE producir un reporte Markdown versionado en `docs/security/reviews/` con metadatos (fecha, SHA del repo, SHA del playbook, alcance, ejecutor), checks/comandos ejecutados, resumen de hallazgos y limitaciones.

#### Scenario: La revisión deja evidencia auditable
- **WHEN** se completa una revisión OWASP con alcance definido
- **THEN** existe un reporte en `docs/security/reviews/` con los metadatos y secciones de hallazgos requeridas

### Requirement: Revisión disparada por cambios sensibles
Los cambios OpenSpec que toquen superficies sensibles (autenticación/autorización, pagos/webhooks, secretos/config, MCP, postura de dependencias/seguridad o exposición de API pública) DEBEN identificar los plays OWASP aplicables e incluir una tarea de revisión de seguridad con artefacto de evidencia esperado.

#### Scenario: Un cambio sensible incluye tarea de revisión
- **WHEN** una propuesta/diseño toca auth, pagos, webhooks, secretos/config, MCP o seguridad de dependencias
- **THEN** las tareas del cambio incluyen una revisión OWASP y la verificación referencia el reporte producido o una justificación de “no aplica”

### Requirement: Los gates deterministas siguen siendo autoritativos
Las revisiones agénticas OWASP DEBEN complementar, no reemplazar, los gates deterministas. El proyecto DEBE mantener `pnpm verify` (y linters/tests de seguridad existentes) como gate autoritativo de regresión.

#### Scenario: La revisión agéntica no omite verify
- **WHEN** una revisión agéntica OWASP no reporta hallazgos
- **THEN** el cambio igualmente requiere que pasen los checks deterministas relevantes (`pnpm verify` / tests de alcance) antes de completarse
