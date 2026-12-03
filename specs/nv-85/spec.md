# NV-85 — Menú del negocio

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [112. Menú del lugar](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-Menu), [113. Detalle de producto](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-MenuProducto), [114. Mi menú (negocio)](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegMenu), [115. Agregar producto al menú](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegProducto) y [122. Secciones del menú (negocio)](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegSecciones). Rama `feat/nv-85-menu-negocio`. **Implementada en parte (2026-12-02); falta el teléfono.**

## 1. Objetivo

Que el negocio publique su menú y el cliente lo vea en la ficha del lugar y lo sume a su plan.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene el menú (`POST`/`PATCH`/`DELETE /negocios/{id}/menu`, `GET /lugares/{id}/menu`) y la app no lo usa. Osmar validó el diseño de las pantallas 112 a 115 y 122.

### Historias y criterios de aceptación

- [ ] 114 «Mi menú»: contadores (productos, disponibles, no disponibles), chips por sección y lista con interruptor «Disponible» por producto (`PATCH` con `disponible` e `If-Match`). **Parcial: lista por sección con sus totales; sin interruptor ni no disponibles.**
- [x] 115 «Nuevo producto»: foto (imagen de nv-45), nombre, descripción, precio, categoría (sección) y «Disponible» (sin «Platillo del día»); «Guardar producto» hace `POST` o `PATCH`. **Solo `POST` (D-85a), con etiquetas y sin el interruptor «Disponible».**
- [ ] 122 «Secciones del menú»: lista de secciones con conteo; arrastrar cambia el orden (se guarda con `orden` de cada platillo); una sección sin productos no se muestra al cliente. **Bloqueado por backend.**
- [x] 112 «Menú del lugar» desde 33_Detalle: chips por sección y platillos con precio y etiquetas (sin «Agregar a mi plan» ni total).
- [x] 113 «Detalle de producto»: foto, nombre, etiquetas, precio y descripción (sin tamaños, extras ni cantidad).
- [ ] Borrar un producto pide confirmación (`DELETE` con `If-Match`). **Bloqueado por backend.**

### No-alcance

- Pedidos o pagos de platillos.

### Estados

Menú vacío, agotado, conflicto de versión (409), tope de 200 platillos (409 `limite_menu`) y error.

### Depende de

Rutas que faltan en el backend: ver «Decisiones al implementar» en §3.

## 3. Contratos (API y navegación)

- `POST`, `PATCH` y `DELETE /api/v1/negocios/{id}/menu[/{item_id}]`.
- `GET /api/v1/lugares/{id}/menu?q=&seccion=`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Diferencias con el diseño (decisión de Osmar, 2026-12-02: lo que la API no tiene queda fuera)

- **Fuera:** tamaños y extras (113: «Mediano +$7», «Leche de avena +$8»). La API no tiene variantes.
- **Fuera:** «Platillo del día» y «Más vendido» (112, 114). La API no los tiene y Wherever no registra ventas.
- **Se adapta:** en la API la sección es un texto por platillo. 122 arma las secciones con ese texto; renombrar una cambia todos sus platillos y no hay secciones vacías (se quita «Bebidas frías · 0 productos»).
- **Fuera:** «Agregar a mi plan», cantidad y total (112, 113). La API no tiene pedido ni carrito.

### Decisiones al implementar (2026-12-02)

- **D-85a (falta en el backend, confirmado en `internal/negocios/menu`, 2026-12-02):** no hay lectura del menú para el dueño. `GET /lugares/{id}/menu` oculta los no disponibles y no manda `version` ni `orden`, así que no se puede editar, apagar, reordenar ni borrar. El usuario aprobó el 2026-12-02 hacer solo lo que la API permite. Hace falta `GET /negocios/{id}/menu` con los datos de `ItemResponse`.
- **D-85b:** un producto nuevo siempre nace disponible. Uno no disponible desaparecería de la app sin forma de recuperarlo.
- Un producto mal escrito no se puede corregir desde la app hasta resolver D-85a.

## 4. Modelo de datos

`MenuItemDto` (`seccion`, `nombre`, `descripcion`, `precio`, `etiquetas`, `foto_url`, `disponible`, `orden`, `version`) y `MenuSectionDto`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño edita; textos pasan por la moderación del servidor.

## 6. Tests / Gates

- Unit: ViewModels de 112, 114, 115 y 122 (orden de secciones y disponible).
- Data: repositorio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA publica 3 platillos en 2 secciones.

Archivos reales:

- Unit: `MenuViewModelsTest`.
- Data: `BusinessMenuIntegrationTest`.
- Capturas en `ScreenshotTest`.
- Teléfono: **pendiente** (`docs/pruebas-telefono.md` #62).

## 7. Plan de entrega

Un PR: "feat(nv-85): menú del negocio". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-02): implementada en parte; pruebas JVM, ktlint y detekt verdes en local; lo demás, en la CI del PR. Faltan la prueba en teléfono, cotejar con el canvas y la revisión de Osmar.
