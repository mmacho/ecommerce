# catalog Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Listado público paginado

El sistema DEBE exponer `GET /api/products` sin autenticación, con paginación (`page`, `size`),
ordenación (`sort`) y un tamaño máximo acotado por configuración. La respuesta DEBE ser un sobre
estable (`content`, `page`, `size`, `totalElements`, `totalPages`), nunca entidades JPA.

#### Scenario: Primera página ordenada por nombre

- **WHEN** un cliente pide `GET /api/products?page=0&size=9&sort=name,asc`
- **THEN** recibe 200 con 9 productos como máximo
- **AND** `page=0` y `totalElements` refleja todo el catálogo activo
- **AND** cada elemento contiene `id`, `name`, `price`, `stock`, `categorySlug` y `categoryName`

#### Scenario: Tamaño de página fuera de límite

- **WHEN** se pide `size=10000`
- **THEN** el servidor aplica el máximo configurado (50), no devuelve 10 000 filas

### Requirement: Filtros combinables

El sistema DEBE permitir combinar `q`, `category`, `minPrice`, `maxPrice` e `inStock` en la misma
consulta. Los filtros ausentes o vacíos DEBEN ignorarse. La implementación DEBE usar
`Specification` tipadas, nunca concatenación de JPQL con datos del usuario.

#### Scenario: Texto + categoría + stock

- **WHEN** se consulta `?q=aurora&category=audio&inStock=true`
- **THEN** solo aparecen productos activos cuyo nombre o descripción contiene "aurora"
- **AND** pertenecen a la categoría `audio`
- **AND** tienen `stock > 0`

#### Scenario: Rango de precio

- **WHEN** se consulta `?minPrice=10&maxPrice=50`
- **THEN** todos los productos devueltos tienen `10 <= price <= 50`

#### Scenario: Sin resultados

- **WHEN** se consulta `?q=zzzz-no-existe`
- **THEN** recibe 200 con `content: []` y `totalElements: 0`

### Requirement: Búsqueda insensible a mayúsculas

La búsqueda textual DEBE ser case-insensitive y DEBE apoyarse en índices trigram de PostgreSQL.

#### Scenario: Mayúsculas y minúsculas

- **WHEN** se busca `ALTAVOZ` y `altavoz`
- **THEN** ambos devuelven el mismo producto

### Requirement: Detalle de producto

El sistema DEBE exponer `GET /api/products/{id}`. Un producto inexistente o inactivo DEBE
devolver 404 como `ProblemDetail`.

#### Scenario: Producto inexistente

- **WHEN** se pide un UUID que no existe
- **THEN** recibe 404 con `code: resource-not-found`
- **AND** la respuesta incluye `correlationId`

### Requirement: Reserva de stock con bloqueo optimista

El módulo DEBE exponer `CatalogApi.reserveStock(productId, quantity)` de forma transaccional. Si
no hay stock suficiente DEBE lanzar un conflicto de negocio. La entidad `Product` DEBE tener
`@Version` para impedir dos reservas concurrentes sobre la misma fila.

#### Scenario: Reserva válida

- **WHEN** hay 10 unidades y se reservan 3
- **THEN** el stock queda en 7
- **AND** se devuelve una instantánea con nombre y precio

#### Scenario: Reserva sin stock

- **WHEN** hay 2 unidades y se reservan 3
- **THEN** la operación falla con 409
- **AND** el stock no cambia

#### Scenario: Dos compradores por la última unidad

- **WHEN** dos transacciones reservan 1 unidad de un producto con stock 1
- **THEN** exactamente una confirma
- **AND** la otra falla por bloqueo optimista (409)
- **AND** el stock final es 0

### Requirement: Administración de productos

`POST /api/products` y `PUT /api/products/{id}` DEBEN requerir un JWT con rol `ADMIN`. Un usuario
`USER` DEBE recibir 403. El `slug` DEBE ser único (409 si se repite) y la categoría DEBE existir.

#### Scenario: Usuario normal intenta crear

- **WHEN** un `USER` autenticado hace `POST /api/products`
- **THEN** recibe 403 y no se crea nada

#### Scenario: Admin crea un producto

- **WHEN** un `ADMIN` envía datos válidos con un `slug` nuevo
- **THEN** recibe 201 con el producto creado
- **AND** el producto aparece en el catálogo público
