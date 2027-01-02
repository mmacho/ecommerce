# flyway-per-module Specification

## ADDED Requirements

### Requirement: Module-aware Flyway migrations
The backend SHALL use Spring Modulith module-aware Flyway migrations so root cross-cutting migrations and module-owned migrations have explicit history ownership.

#### Scenario: Fresh database bootstrap
- **WHEN** the backend starts on an empty PostgreSQL database
- **THEN** root migrations in `db/migration/__root__` apply successfully
- **AND** module schemas/tables exist as before
- **AND** per-module Flyway history tables are created by Modulith

#### Scenario: Existing database upgrade
- **WHEN** the backend starts on a database with V1?V11 already applied in `public.flyway_schema_history`
- **THEN** no legacy migration is re-applied
- **AND** existing data remains intact
- **AND** per-module Flyway history tables are baselined without destructive DDL

### Requirement: Future module migration ownership
New module-specific migrations SHALL be placed under `db/migration/<module>/` and versioned within that module scope.

#### Scenario: New module migration
- **WHEN** a developer adds a migration for a single module
- **THEN** it is placed in that module folder
- **AND** it uses module-scoped versioning per Modulith conventions
