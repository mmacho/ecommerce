# Spec - Corrección de Errores Detectados por el Harness

## Requirements

| ID | Requisito SHALL | Prioridad |
|----|----------------|-----------|
| R1 | BootUI reglas `duplicated.beans` y `circular.dependencies` activas en desarrollo reporten 0 problemas en application context | Must |
| R2 | CodeQL y Gitleaks workflows Green sin problemas nuevos (o con ignores documentados) | Must |
| R3 | JaCoCo coverage maintainida >= 80% en phase verify | Must |
| R4 | ForbiddenSourcePatternsTest passing (0 violaciones System.out/err/printStackTrace) | Must |
| R5 | `pnpm verify` siga verde luego de correcciones | Must |
| R6 | No se introduzcan `System.out`/`System.err`/`printStackTrace` nuevos a `src/main/java` | Must Not |

## Scenarios

### Scenario 1: BootUI diagnósticos limpios

Given: BootUI activado con `BOOTUI_ENABLED=true` y reglas `duplicated.beans`/`circular.dependencies`
When: Se inspecciona `http://localhost:8080/bootui` o se revisan logs de arranque
Then: No beans duplicados reportados
And: No dependencias circulares reportadas
And: BootUI se desactiva en producción (`BOOTUI_ENABLED=false`)

### Scenario 2: CodeQL y Gitleaks limpios

Given: Workflows GitHub Actions CodeQL y Gitleaks se ejecutan en push a main y PRs
When: Se revisan alerts reportadas en GitHub Security tab
Then: No hay alerts críticas o todas tienen explicación documentada en excludes
And: No secretos hardcodeados detectados en src/main/java

### Scenario 3: JaCoCo cobertura maintainida

Given: `pnpm verify` o `mvn verify` se ejecuta
When: Revisar reporte `target/site/jacoco/index.html` de cobertura de línea
Then: Cobertura de línea >= 80% (BUNDLE/LINE COVEREDRATIO)
And: No haya regresión de cobertura comparado con cambio 002

### Scenario 4: ForbiddenSourcePatternsTest

Given: Test se ejecuta como parte del build
When: Se revisan resultados del test
Then: 0 violaciones reportadas para System.out, System.err, printStackTrace en src/main/java

### Scenario 5: pnpm verify global

Given: Se ejecuta `pnpm verify` (o equivalente `mvnw -B -ntp test-compile spotless:check checkstyle:check test`)
When: Se ejecuta el comando completo
Then: Build SUCCESS
And: 0 fallos de test, 0 errores de spotless/checkstyle

## Specs Técnicas

### JaCoCo threshold mantenimiento

El umbral 80% de línea (`BUNDLE/LINE COVEREDRATIO >= 0.80`) se mantiene tal como fue definido en cambio 002. Cualquier nueva clase o método crítico debe tener test asociado para no bajar el umbral.

### BootUI en desarrollo vs producción

- Desarrollo: `BOOTUI_ENABLED=true` + `BOOTUI_RULE_DUPLICATED_BEANS=true` + `BOOTUI_RULE_CIRCULAR_DEPS=true`
- Producción: `BOOTUI_ENABLED=false` (por defecto via sistema properties)

### ArchUnit consistencia

Reglas mantienen su intención arquitectural:
- `domain→no web`: ninguna clase en `*.internal.domain` debe depender de `*.internal.web`
- `web→no dominio`: ninguna clase en `*.internal.web` debe depender de `*.internal.domain`

Estas reglas no debilitarse bajo ningun circunstancia segun fail-closed principle.

## Traceability

- Links to: `proposal.md`, `design.md`, `tasks.md`, `AGENTS.md`, `2026-12-24-002-harness`, `2026-12-24-003-sonarqube`
- Related to: Detection of errors by harness tools during verification phase
