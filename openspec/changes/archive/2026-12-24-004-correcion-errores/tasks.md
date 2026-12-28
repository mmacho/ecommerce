# Tareas - Corrección de Errores Detectados

## 0 - Descubrimiento y especificaciòn

- [ ] Escribir `proposal.md` con impacto y fuera de alcance.
- [ ] Escribir la spec delta en `specs/correcion-errores/spec.md` con requisitos SHALL y escenarios.
- [ ] Documentar decisiones, alternativas y trade-offs en `design.md`.
- [ ] Registrar ADRs en `docs/adr/` para las decisiones con consecuencias de largo plazo.

## 1 - Corrección BootUI: beans duplicados y circulares

- [ ] Activar reglas `bootui.rule.duplicated.beans` y `bootui.rule.circular.dependencies` en entorno de desarrollo.
- [ ] Ejecutar BootUI UI en `http://localhost:8080/bootui` y revisar lista de beans duplicados y dependencias circulares.
- [ ] Corregir beans duplicados: consolidar `@Component`/ `@Service` repetidos en el mismo paquete.
- [ ] Corregir dependencias circulares: refactorizar inyección de dependencias, extraer interfaces si es necesario.
- [ ] Verificar que BootUI se desactiva en producción (`bootui.enabled=${BOOTUI_ENABLED:off}`).

## 2 - CodeQL y Gitleaks: revisión y ajustes

- [ ] Revisar reportes del workflow GitHub Action CodeQL y Gitleaks.
- [ ] Ajustar excludes/ignores en `.github/workflows/codeql.yml` y `.github/workflows/gitleaks.yml` con explicaciones comentadas.
- [ ] Corregir cualquier secreto hardcodeado nuevo que haya sido detectado.
- [ ] Verificar que workflows Green pass sin falsos positivos.

## 3 - JaCoCo: optimización de cobertura

- [ ] Ejecutar `mvn verify` y revisar reporte `target/site/jacoco` de huecos de cobertura.
- [ ] Identificar clases/métodos sin cobertura que puedan tener tests baratos añadidos.
- [ ] Añadir @WebMvcTest o pure unit tests para classes sin cobertura crítica.
- [ ] Verificar que `pnpm verify` siga verde con cobertura >= 80%.

## 4 - ArchUnit: revisión de reglas de capa

- [ ] Revisar reglas ArchUnit (`domain→no web`; `web→no dominio`) contra codigo actual.
- [ ] Ajustar descriptivas de paquetes si el codigo ha evolucionado desde cambio 002.
- [ ] Verificar que ArchUnit tests sigan pasando (0 violaciones).
- [ ] Documentar cualquier ajuste con un ADR si es necesario.

## 5 - ForbiddenSourcePatternsTest: validación continua

- [ ] Ejecutar `ForbiddenSourcePatternsTest` y verificar 0 violaciones de System.out/err/printStackTrace.
- [ ] Revisar que no hayan sido introducidas nuevas violaciones en src/main/java.
- [ ] Corregir cualquier violación nueva encontrada.

## 6 - AGENTS.md update

- [ ] Agregar nota en `AGENTS.md` sobre la correcciòn de errores del harness: "BootUI diagnósticos activos en desarrollo, CodeQL/Gitleaks reportes ajustados, JaCoCo cobertura maintainida".

## 7 - Verificaciòn y cierre

- [ ] `pnpm verify` verde (JaCoCo 80%, ArchUnit, Spotless, Checkstyle).
- [ ] BootUI diagnósticos limpios (o documentados).
- [ ] CodeQL/Gitleaks workflows green.
- [ ] Tasks marcados solo cuando el escenario correspondiente està cubierto.
- [ ] `openspec archive 004-correcion-errores`.

## 8 - Opcionales (fuera por defecto)

- [ ] BootUI reglas permanentes activas (no solo desarrollo).
- [ ] Nuevos tests de integración para cobertura adicional.
- [ ] Migración a otra plataforma de análisis estático.
