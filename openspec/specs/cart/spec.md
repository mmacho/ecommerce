# cart Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Carrito persistente por usuario

El sistema DEBE mantener un carrito por usuario autenticado (derivado del `sub` del JWT) y DEBE
persistirlo en base de datos. Todas las rutas `/api/cart/**` DEBEN exigir autenticación.

#### Scenario: Usuario sin sesión

- **WHEN** un cliente anónimo llama a `GET /api/cart`
- **THEN** recibe 401
- **AND** no se crea ningún carrito

#### Scenario: Aislamiento entre usuarios

- **WHEN** el usuario A añade un producto y el usuario B consulta su carrito
- **THEN** B no ve la línea de A

### Requirement: Añadir artículos validando disponibilidad

`POST /api/cart/items` DEBE validar que el producto existe y que hay stock suficiente en el
momento de añadir. DEBE guardar una instantánea de nombre y precio. Si la cantidad pedida supera
el stock DEBE responder 409.

#### Scenario: Añadir disponible

- **WHEN** se añaden 2 unidades de un producto con stock
- **THEN** el carrito devuelve la línea con cantidad 2 y subtotal correcto

#### Scenario: Superar el stock

- **WHEN** se intentan añadir 999 unidades
- **THEN** recibe 409 con un mensaje que indica las unidades disponibles

#### Scenario: Producto inexistente

- **WHEN** se añade un UUID que no existe
- **THEN** recibe 404

### Requirement: Fusión de líneas duplicadas

Añadir el mismo producto dos veces DEBE incrementar la cantidad de la línea existente, no crear
una segunda línea (restricción única `(cart_id, product_id)`).

#### Scenario: Añadir dos veces

- **WHEN** se añade 1 unidad y luego otra del mismo producto
- **THEN** existe una sola línea con cantidad 2

### Requirement: Modificar cantidad y eliminar

`PATCH /api/cart/items/{productId}` DEBE aceptar una cantidad no negativa. Cantidad 0 DEBE
eliminar la línea. `DELETE` DEBE eliminar una línea o vaciar el carrito completo. Los cambios DEBEN
volver a validar stock cuando la cantidad aumenta.

#### Scenario: Cantidad cero elimina

- **WHEN** se hace `PATCH` con `{"quantity": 0}`
- **THEN** la línea desaparece

#### Scenario: Aumentar por encima del stock

- **WHEN** la cantidad supera el stock actual
- **THEN** recibe 409 y la cantidad no cambia

### Requirement: Cálculo de totales

La respuesta del carrito DEBE incluir `items`, `itemCount` (suma de cantidades) y `total` (suma de
subtotales), calculados en el servidor. El cliente no es la fuente de verdad del importe.

#### Scenario: Total consistente

- **WHEN** hay 2 líneas
- **THEN** `total = Σ(unitPrice × quantity)`
- **AND** `itemCount = Σ(quantity)`

### Requirement: Concurrencia

El carrito DEBE usar `@Version` para que dos pestañas que modifican a la vez no se pisen
silenciosamente; el conflicto se DEBE traducir a 409.

#### Scenario: Dos pestañas

- **WHEN** dos peticiones concurrentes modifican el mismo carrito
- **THEN** una puede fallar con 409 y el cliente puede reintentar con datos frescos
