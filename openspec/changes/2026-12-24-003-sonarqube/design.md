# Diseño - Integración SonarQube

## Contexto

El repositorio ya tiene gates locales (JaCoCo 80%, Checkstyle, SpotBugs/PMD, ESLint/TS/tests). SonarQube Cloud se añade como análisis continuo complementario (calidad, bugs, smells, hotspots, cobertura agregada) para backend + frontend.

## Decisiones

### D1 - Scanner genérico en CI (no plugin Maven)
**Decisión**: usar `SonarSource/sonarqube-scan-action` en GitHub Actions con `sonar-project.properties` en raíz.
**Alternativas**: (1) `sonar-maven-plugin` + `mvn sonar:sonar` (backend-only). Rechazada: el repo es monorepo (Java + Angular) y el enfoque Maven no cubre frontend de forma natural.
**Trade-off**: el workflow debe construir/tests antes del scan para generar reportes de cobertura.

### D2 - Configuración monorepo
**Decisión**: `sonar-project.properties` en raíz con:
- `sonar.organization=mmacho`, `sonar.projectKey=mmacho_ecommerce`
- fuentes/tests backend (`apps/backend/src`) y frontend (`apps/frontend/src`)
- cobertura JaCoCo (`apps/backend/target/site/jacoco/jacoco.xml`) y lcov (`apps/frontend/coverage/lcov.info`)
- exclusiones (`schema.d.ts` generado, tests, dist/target/node_modules)

**Trade-off**: hay que mantener rutas de reportes alineadas con el tooling.

### D3 - Workflow GitHub Actions
**Decisión**: `.github/workflows/sonar.yml` en push a `main` y PRs; ejecuta verify backend, tests frontend con coverage, copia dependencias Java para análisis, y lanza scan.
**Seguridad**: `SONAR_TOKEN` en GitHub Secrets; sin secretos en repo; `permissions: contents: read`; checkout sin persist-credentials.

### D4 - SonarCloud como fuente de análisis, gates locales como fuente de bloqueo
**Decisión**: mantener `pnpm verify` como gate determinista local/CI. SonarCloud aporta visibilidad/calidad; Quality Gate en SonarCloud se alinea al 80% de cobertura.
**Trade-off**: evitar duplicar lógica de bloqueo en dos sitios salvo decisión explícita.

### D5 - DX local
**Decisión**: no levantar SonarQube server en Docker (pesado). Usar SonarLint connected mode en VS Code contra SonarCloud.
