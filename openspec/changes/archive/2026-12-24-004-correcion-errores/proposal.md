> Estado: **superseded / cerrado**. Absorbido por 002-harness, hardening CI/agentic, y 003-sonarqube (enfoque real). No se mantiene como backlog activo; futuros hallazgos se tratarán como cambios/issues concretos.

# Cambio 004 - Corrección de Errores Detectados por el Harness

## Why

Luego de implementar el harness de verificaciòn 2026-12-24-002-harness, el arnes de herramientas quedo integrado:
- JaCoCo con umbral 80% en phase verify
- ArchUnit 2 reglas de capa (domain↔web prohibidas)
- CodeQL y Gitleaks en CI
- BootUI activado con reglas de diagnostico
- ForbiddenSourcePatternsTest guardando System.out/err/printStackTrace

Sin embargo, el cambio no incluyó la correcciòn activa de los problemas que esas herramientas detectan. Este cambio cierra esa brecha al:
1. Corregir beans duplicados detectados por BootUI
2. Abordar problemas de seguridad encontrados por CodeQL y Gitleaks
3. Ajustar reglas ArchUnit si es necesario por el codigo actual
4. Optimizar cobertura JaCoCo donde hay huecos
5. Validar que no haya System.out/err/printStackTrace en main sources

## What Changes

- **BootUI**: Activar reglas `duplicated.beans` y `circular.dependencies`; corregir beans duplicados y dependencias circulares en el application context.
- **CodeQL**: Aplicar queries personalizadas para este repo y corregir problemas reportados.
- **Gitleaks**: Verificar y corregir cualquier secreto hardcodeado que el workflow haya detectado (o confirmar que el repo esta limpio).
- **ArchUnit**: Revisar reglas de capa contra el codigo actual; ajustar si el codigo evoluciono desde el cambio 002.
- **JaCoCo**: Identificar huecos de cobertura y añadir tests baratos (@WebMvcTest, @DataJpaTest, pure unit tests) para llegar al 80% de manera sostenible.
- **System.out/err/printStackTrace**: Validar que el test ForbiddenSourcePatternsTest siga pasando y no hay nuevas violaciones.

## Capacidades afectadas

| Capacidad | Spec |
| --- | --- |
| Correccioò de errores en harness | `specs/correcion-errores/spec.md` |

## Impacto

- **Backend**: `apps/backend/pom.xml` (ajustes menores), `apps/backend/src/test/java/` (nuevos tests o ajustes), `src/main/java/` (correcciòn de problemas).
- **CI**: `.github/workflows/ codeql.yml, gitleaks.yml` (ajustes de queries / ignore rules).
- **Docs**: `AGENTS.md` (nota sobre errors detectados y corregidos).
- **Frontend**: sin cambios.
- **E2E**: sin cambios.

## Fuera de alcance (deliberadamente)

- Rediseño arquitectnico mayor (por ejemplo, refactor completo de beans o migracion de modulos).
- Crear nuevos tests de comportamiento o E2E solo para subir cobertura.
- Cambiar formatter o checkstyle rules (ya estan definidos).
- Migrar a otra plataforma de CI (GitHub Actions se queda).

## Riesgos y mitigaciòn

| Riesgo | Mitigaciòn |
| --- | --- |
| Correcion introducià nuevos bugs | Corregir uno por uno, verificar tests existentes pasen.
| CodeQL/Gitleaks generen muchos falsos positivos | Revisar queries y addignores explicados.
| ArchUnit reglas fallen por evolucion natural del codigo | Actualizar reglas con ADR correspondientes, no debilitar tests.

## Criterio de aceptaciòn

- BootUI reglas activas no reportan beans duplicados ni circulares en contexto de prueba.
- CodeQL y Gitleaks no reportan problemas nuevos en el reporte del workflow.
- JaCoCo coverage se mantiene o mejora (se agreguen tests baratos necesarios).
- ForbiddenSourcePatternsTest siga pasando (0 violaciones de System.out/err/printStackTrace).
- `pnpm verify` siga verde.

## Anti-vibe-coding (checklist)

- [x] Què alternativas rechazà y por què? D1-D5.
- [x] Cuàl es el failure mode de cada elecciòn? Falsos positivos, build roto, coverage baja.
- [x] Quà parte es simplificaciòn de aprendizaje? Revisar reports de cada herramienta.
- [x] Quà parte es producciòn-ready? Tests unitarios y CI passing.