# storefront-ux Specification

## ADDED Requirements

### Requirement: Textos UI sin mojibake
La interfaz del storefront DEBE renderizar textos en español con codificación UTF-8 correcta (acentos, eñes y símbolos) en navegación, catálogo, carrito, checkout, avisos y autenticación.

#### Scenario: Renderizado correcto de textos
- **WHEN** el usuario abre cualquier página del storefront
- **THEN** los textos visibles muestran caracteres UTF-8 correctos
- **AND** no aparecen secuencias de mojibake (por ejemplo `Cat�logo`, `paginaci�n`, `a�adido`)

### Requirement: Catálogo con filtros visibles y coherentes
La página de catálogo DEBE mantener sincronizado el estado visible de los filtros con el estado real de búsqueda.

#### Scenario: Limpiar filtros restablece el input visible
- **WHEN** el usuario escribe un término de búsqueda y pulsa "Limpiar"
- **THEN** el campo de búsqueda queda vacío visualmente
- **AND** los filtros de categoría/stock/página vuelven a su estado inicial
- **AND** la lista de productos se recarga sin filtros

#### Scenario: Búsqueda y filtros combinables
- **WHEN** el usuario aplica búsqueda, categoría y/o disponibilidad
- **THEN** el listado muestra solo productos que cumplen los filtros
- **AND** la paginación y el contador reflejan el resultado filtrado

### Requirement: Estados de carga, vacío y error accionables
Las pantallas con datos remotos DEBE mostrar estados de carga, vacío y error comprensibles y accesibles.

#### Scenario: Carga de catálogo
- **WHEN** el catálogo está cargando
- **THEN** se muestra un estado de carga visible (skeleton o indicador equivalente)
- **AND** el estado se anuncia de forma accesible (`role="status"` o equivalente)

#### Scenario: Error de catálogo
- **WHEN** la carga de productos falla
- **THEN** se muestra un mensaje de error claro y accionable
- **AND** el usuario puede reintentar o ajustar filtros sin recargar manualmente la app

#### Scenario: Sin resultados
- **WHEN** los filtros no devuelven productos
- **THEN** se muestra un estado vacío con guía para limpiar filtros o cambiar búsqueda

### Requirement: Feedback de acciones de compra
Las acciones de carrito/checkout DEBE dar feedback inmediato, prevenir dobles envíos accidentales y mostrar errores de forma segura.

#### Scenario: Añadir al carrito con éxito
- **WHEN** el usuario añade un producto disponible
- **THEN** la UI confirma la acción con feedback visible
- **AND** el contador del carrito se actualiza

#### Scenario: Error al mutar carrito
- **WHEN** una operación de carrito falla (conflicto de versión, red, validación)
- **THEN** se muestra un mensaje seguro basado en `ProblemDetail`
- **AND** los controles vuelven a un estado usable

#### Scenario: Confirmación de acción destructiva
- **WHEN** el usuario intenta vaciar el carrito
- **THEN** la UI solicita confirmación antes de ejecutar la acción

### Requirement: Checkout claro y resiliente
El checkout DEBE presentar el progreso del pedido/pago y manejar estados asíncronos y errores de forma comprensible.

#### Scenario: Espera de confirmación de pago
- **WHEN** el usuario simula un pago y el pedido sigue pendiente por procesamiento asíncrono
- **THEN** la UI muestra un estado de procesamiento con contexto
- **AND** actualiza el estado final a pagado o fallido cuando el backend lo confirma

#### Scenario: Conflicto de versión o precondición
- **WHEN** el backend responde 412 o 428 en una mutación versionada
- **THEN** la UI informa el problema y ofrece una acción de recuperación (recargar/reintentar)

### Requirement: Accesibilidad AA en páginas clave
Las páginas clave del storefront (catálogo, carrito, checkout, avisos, login) DEBE ser navegables por teclado y no presentar violaciones axe serias/críticas.

#### Scenario: Navegación por teclado
- **WHEN** un usuario navega con teclado
- **THEN** existe un skip link funcional al contenido principal
- **AND** el foco visible es perceptible en enlaces, botones y campos
- **AND** los controles interactivos son operables sin ratón

#### Scenario: Auditoría axe en páginas clave
- **WHEN** se ejecuta la auditoría automática de accesibilidad en páginas clave
- **THEN** no hay violaciones con impacto `serious` o `critical`
- **AND** la regla de contraste no se desactiva salvo justificación documentada en el change

### Requirement: Responsive y consistencia visual
El storefront DEBE mantener legibilidad y usabilidad en móvil y escritorio con un sistema visual consistente.

#### Scenario: Layout móvil
- **WHEN** el usuario visualiza el storefront en viewport móvil
- **THEN** la navegación, filtros, cards, carrito y checkout permanecen legibles y operables
- **AND** no hay overflow horizontal que impida el uso

#### Scenario: Regresión visual controlada
- **WHEN** se ejecutan pruebas visuales de pantallas clave
- **THEN** los cambios de UI coinciden con el baseline aprobado del rediseño
- **AND** las diferencias no aprobadas hacen fallar la verificación
