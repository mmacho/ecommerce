> Estado: **implementado (monorepo SonarCloud + CI)**. Enfoque real: `sonarqube-scan-action` + `sonar-project.properties` en raíz (backend+frontend), no plugin Maven-only.

﻿# Cambio 003 - SonarQube Integration

## Why

El repo ya tiene un harness de verificación robusto (JaCoCo 80%, ArchUnit, CodeQL, Gitleaks, BootUI, TDD, DevTools). Queremos integrar Sonar (SonarCloud o SonarQube) para:

1. Tener una plataforma estándar de la industria para análisis de código, vulnerabilidades y calidad.
2. Tener un reporte centralizado que no dependa solo del build local.
3. Cubrir tanto backend (Java) como frontend (Angular/TypeScript) en un análisis monorepo.
4. Mantener alineado el umbral 80% de JaCoCo y la cobertura frontend con el Quality Gate.

## What Changes

- **Backend (Maven)**: integrar `sonar-maven-plugin` / configuración Sonar en `apps/backend/pom.xml` y propiedades Sonar.
- **Frontend (Angular/TS)**: incluir análisis del frontend (`apps/frontend/src`, TypeScript/HTML/SCSS) con cobertura LCOV de Vitest (`coverage/lcov.info`) y exclusiones de código generado (`src/app/core/api/schema.d.ts`, etc.).
- **Monorepo**: definir estrategia de proyecto(s) Sonar (un proyecto monorepo con módulos backend/frontend, o proyectos separados por `sonar.projectKey`); preferir una configuración clara y reproducible.
- **CI GitHub Actions**: workflow opcional `.github/workflows/sonarqube-analysis.yml` para PRs/push a main; ejecuta tests/coverage backend+frontend antes del scan.
- **Secretos**: token vía `SONAR_TOKEN` (GitHub Secret), nunca hardcodeado.
- **Quality Gate**: falla en cobertura insuficiente (nuevo código) y issues nuevos críticos; sin romper el baseline existente sin plan.

## Capacidades Afectadas

| Capacidad | Spec |
| --- | --- |
| Integración continua / calidad | `specs/sonarqube/spec.md` |

## Impacto

- **Backend**: `apps/backend/pom.xml` (plugin/properties Sonar), posible `sonar-project.properties`.
- **Frontend**: configuración Sonar para TS/Angular, reporte LCOV (`pnpm --filter frontend test:coverage`), exclusiones de generado.
- **CI**: `.github/workflows/sonarqube-analysis.yml`.
- **Docs**: `AGENTS.md` / docs de ingeniería (setup, variables, cómo correr scan local).
- **E2E**: sin cambios.

## Fuera de alcance (deliberadamente)

- No modificar JaCoCo existente ni bajar umbrales.
- No crear tests artificiales solo para subir cobertura.
- No cambiar arquitectura ni reglas ArchUnit.
- No integrar con Azure DevOps/Jenkins (solo GitHub Actions).

## Riesgos y mitigación

| Riesgo | Mitigación |
| --- | --- |
| Token Sonar expuesto | GitHub Secret `SONAR_TOKEN`, nunca en repo. |
| Build lento | Scan separado del `pnpm verify` normal; ejecutar en CI/nightly o PR según coste. |
| Quality Gate demasiado estricto | Empezar con "new code" y endurecer gradualmente. |
| Ruido por código generado frontend | Excluir `src/app/core/api/schema.d.ts` y artefactos generados. |

## Criterio de aceptación

- `sonar` scan analiza backend Java y frontend TS/Angular.
- Cobertura backend (JaCoCo XML) y frontend (LCOV) visible en Sonar.
- El Quality Gate no rompe el baseline por deuda antigua sin plan; sí falla en regresiones nuevas.
- No hay secretos en repo.
- El workflow GitHub pasa sin exponer tokens.

## Anti-vibe-coding (checklist)

- [x] ¿Qué alternativas rechacé y por qué? D1-D8.
- [x] ¿Cuál es el failure mode de cada elección? Token expuesto, build lento, gate estricto.
- [x] ¿Qué parte es simplificación de aprendizaje vs producción-ready? Setup inicial + gate gradual.
- [x] ¿Qué parte es producción-ready? Workflow GitHub + Quality Gate + cobertura backend/frontend.
