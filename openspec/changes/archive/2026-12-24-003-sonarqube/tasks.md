# Tareas - SonarQube Integration

> Estado: **implementado (enfoque monorepo SonarCloud + GitHub Actions)**. Se descartó el enfoque Maven-only del borrador original.

## 0 - Descubrimiento y especificación
- [x] Escribir `proposal.md` con impacto y fuera de alcance.
- [x] Escribir la spec delta en `specs/sonarqube/spec.md` con requisitos y escenarios.
- [x] Documentar decisiones, alternativas y trade-offs en `design.md`.
- [x] Registrar ADR solo si se quiere formalizar la decisión (no bloqueante; decisión ya reflejada aquí).

## 1 - Integración (enfoque real)
- [x] ~~Plugin `sonar-maven-plugin` en `pom.xml`~~ (no necesario). Se usa `SonarSource/sonarqube-scan-action` (scanner genérico) para cubrir monorepo.
- [x] Crear `sonar-project.properties` en raíz con `sonar.organization`, `sonar.projectKey`, fuentes/tests/exclusiones y rutas de cobertura.
- [x] Crear `.github/workflows/sonar.yml` (push a `main` + PR) con build backend (`mvnw verify`/JaCoCo) + frontend coverage (Vitest/lcov) + scan.

## 2 - Cobertura / monorepo
- [x] Backend: importar `apps/backend/target/site/jacoco/jacoco.xml`.
- [x] Frontend: importar lcov (`apps/frontend/coverage/lcov.info`) y excluir `src/app/core/api/schema.d.ts`.
- [x] Añadir `sonar.java.libraries/test.libraries` via `dependency:copy-dependencies` para mejorar precisión Java.

## 3 - Configuración SonarCloud / GitHub
- [x] Automatic Analysis desactivado en SonarCloud.
- [x] Secret `SONAR_TOKEN` creado en GitHub Actions.
- [x] Proyecto SonarCloud operativo: `mmacho_ecommerce`.

## 4 - Quality Gate / verificación
- [x] Alinear Quality Gate en SonarCloud (80% cobertura / condiciones) con el gate del repo (confirmado por usuario, 2027-01-02).
- [x] Confirmar que el workflow Sonar queda verde en `main` tras los últimos fixes y que la cobertura aparece (confirmado por usuario; workflow `sonar.yml` activo en main/PRs).

## 5 - Documentación / DX
- [x] Agregar nota breve en `AGENTS.md`/README sobre SonarCloud (secret, workflow, cobertura).
- [x] Añadir recomendación/config SonarLint en `.vscode` (connected mode a SonarCloud).

## 6 - Cierre
- [x] Marcar verificación final en SonarCloud (Quality Gate / issues) (confirmado por usuario, 2027-01-02).
- [x] Archivar cambio (`openspec archive 2026-12-24-003-sonarqube`) (cerrado por decisión explícita del usuario, 2027-01-02).
