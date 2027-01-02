# SonarQube (monorepo) - Spec

## Requisitos

- El proyecto SHALL analizarse en SonarCloud (`mmacho_ecommerce`) mediante GitHub Actions.
- El análisis SHALL cubrir backend Java y frontend Angular/TS.
- El workflow SHALL generar cobertura antes del scan (JaCoCo backend, lcov frontend).
- Los secretos SHALL venir de GitHub Secrets (`SONAR_TOKEN`); ningún token en el repo.
- La configuración SHALL vivir en `sonar-project.properties` (raíz) y `.github/workflows/sonar.yml`.
- El gate local (`pnpm verify`) SHALL seguir siendo la fuente determinista de bloqueo.

## Escenarios

1. **Push/PR a main**: el workflow Sonar ejecuta build/tests, genera cobertura y publica análisis en SonarCloud.
2. **Cambio backend**: Sonar recibe clases/JaCoCo y reporta issues/cobertura Java.
3. **Cambio frontend**: Sonar recibe fuentes TS/Angular y lcov (excluyendo `schema.d.ts`).
4. **Falta token/config**: el workflow falla de forma explícita (no silent pass).
