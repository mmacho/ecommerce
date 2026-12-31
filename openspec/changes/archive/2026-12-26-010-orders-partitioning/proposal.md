> Estado: **planned / not started** (PoC sin migración de particionado).

﻿# Cambio 010 - Particionado de orders (PoC)

## Why

`orders` y `order_items` crecerán con el tiempo. El acceso principal es por cliente/fecha y por `id`; además conviene mantenimiento por rango temporal (archivado/purga). Se propone PoC de particionado mensual por fecha de partición derivada de UUIDv7.

## What Changes

- Añadir `partition_date` (DATE, mes/rango) a `orders`, derivada de UUIDv7 (`id`) y validada contra `created_at`.
- Cambiar PK de `orders` a compuesta `(id, partition_date)`.
- Añadir columna `order_partition_date` en `order_items` y FK compuesta a `orders(id, partition_date)`.
- Particionar `orders` y `order_items` por RANGE mensual sobre `partition_date` / `order_partition_date`.
- Lookup por API `/api/orders/{id}`: extraer fecha desde UUIDv7 y consultar por `(id, partition_date)`; fallback controlado para IDs legacy no v7 (solo durante migración PoC).
- Migración expand/contract con Flyway (tabla nueva particionada + backfill + swap).

## Impact

- Affected specs: `orders`, `persistence`.
- Affected code: `orders` domain/repo/handlers/queries, `order_items` schema/entity, migraciones Flyway, tests IT.

## Risks

- FKs compuestas y cambios de repositorio (`findById` ya no basta).
- Migración de datos existentes (requiere UUIDv7 o mapeo de partition_date).
- Complejidad operativa de particiones.

## Acceptance

- Orders particionadas por mes.
- Lookup por UUIDv7 funciona sin escanear todas las particiones.
- `pnpm verify` verde.
