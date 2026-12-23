# ADR 0009 · Despliegue en tiers gratuitos

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `infra/`, `.github/workflows/`

## Contexto

El proyecto es de aprendizaje y no debe generar costes. A la vez, debe parecerse a un despliegue
real: frontend estático, API con health checks, base de datos gestionada y configuración por
entorno.

## Decisión

- **Frontend**: Vercel (build estático Angular, SPA rewrites).
- **Backend**: contenedor JVM en un tier gratuito (Render/Koyeb/Fly.io según disponibilidad),
  con `-XX:MaxRAMPercentage=75`, GC serial y C1-only para arranque rápido en poca RAM.
- **PostgreSQL**: servicio gestionado gratuito (Neon/Supabase) en lugar de contenedor propio.
- **Email**: Mailpit en local; en producción, SMTP de un proveedor o email deshabilitado.
- Secretos por variables de entorno; CORS restringido al dominio del frontend.

## Alternativas consideradas

- **Todo en un VPS gratuito**: rechazado, no suele existir de forma fiable y hay que administrar
  sistema operativo, backups y TLS.
- **Backend en Vercel Functions**: rechazado. Spring Boot no encaja en funciones serverless
  efímeras y el arranque en frío de la JVM sería el problema principal.
- **SQLite**: rechazado. Queremos aprender PostgreSQL real (concurrencia, índices, migraciones).

## Consecuencias

- Positivas: coste cero, despliegues separados, experiencias reales (cold start, límites de RAM,
  conexiones de base de datos).
- Compromisos: cold starts de 10-30 s, conexiones limitadas (usar pool pequeño), disco y RAM
  acotados, y el proveedor puede cambiar sus condiciones. La guía de despliegue documenta los
  pasos y las limitaciones.
- El frontend se sirve estático: la API debe ser accesible por HTTPS y CORS.

## Qué debe saber defender el estudiante

Por qué una JVM en 512 MB necesita ajustes explícitos, qué es un cold start y cómo se mitiga, por qué
se separa el frontend estático del backend, y cómo se configuran secretos sin filtrarlos al repo.
