# NV-85 — Menú del negocio

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [112. Menú del lugar](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-Menu), [113. Detalle de producto](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-MenuProducto), [114. Mi menú (negocio)](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegMenu), [115. Agregar producto al menú](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegProducto) y [122. Secciones del menú (negocio)](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegSecciones). Rama `feat/nv-85-menu-negocio`. **Sin ejecutar.**

## 1. Objetivo

Que el negocio publique su menú y el cliente lo vea en la ficha del lugar y lo sume a su plan.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene el menú (`POST`/`PATCH`/`DELETE /negocios/{id}/menu`, `GET /lugares/{id}/menu`) y la app no lo usa. Osmar validó el diseño de las pantallas 112 a 115 y 122.

### Historias y criterios de aceptación

- [ ] 114 «Mi menú»: contadores (productos, disponibles, agotados hoy), chips por sección y lista con interruptor «Disponible» por producto (`PATCH` con `disponible` e `If-Match`).
- [ ] 115 «Nuevo producto»: foto (imagen de nv-45), nombre, descripción, precio, categoría (sección) y «Disponible hoy»; «Guardar producto» hace `POST` o `PATCH`.
- [ ] 122 «Secciones del menú»: lista de secciones con conteo; arrastrar cambia el orden (se guarda con `orden` de cada platillo); una sección sin productos no se muestra al cliente.
- [ ] 112 «Menú del lugar» desde 33_Detalle: chips por sección, platillos con precio y etiquetas, y «Agregar a mi plan» con el total.
- [ ] 113 «Detalle de producto»: foto, nombre, etiquetas, precio, descripción y cantidad.
- [ ] Borrar un producto pide confirmación (`DELETE` con `If-Match`).

### No-alcance

- Pedidos o pagos de platillos.

### Estados

Menú vacío, agotado, conflicto de versión (409), tope de 200 platillos (409 `limite_menu`) y error.

### Depende de

Decidir las brechas con el backend antes de programar 113 completa.

## 3. Contratos (API y navegación)

- `POST`, `PATCH` y `DELETE /api/v1/negocios/{id}/menu[/{item_id}]`.
- `GET /api/v1/lugares/{id}/menu?q=&seccion=`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Brechas entre el diseño y la API

- **Tamaños y extras** (113: «Mediano +$7», «Leche de avena +$8»): la API no tiene variantes. Se dejan fuera o se pide al backend `opciones[]`.
- **Platillo del día y «Más vendido»** (112, 114): la API no los tiene. «Platillo del día» necesita un campo `destacado`; «Más vendido» necesita ventas, que Wherever no registra.
- **Secciones como objeto** (122): en la API la sección es un texto por platillo. Renombrar una sección cambia todos sus platillos; una sección vacía no existe hasta tener un platillo.
- **«Agregar a mi plan»** (112): no hay pedido ni carrito en la API. Se propone que solo sume una nota o un estimado al plan, sin cobro.

## 4. Modelo de datos

`MenuItemDto` (`seccion`, `nombre`, `descripcion`, `precio`, `etiquetas`, `foto_url`, `disponible`, `orden`, `version`) y `MenuSectionDto`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño edita; textos pasan por la moderación del servidor.

## 6. Tests / Gates

- Unit: ViewModels de 112, 114, 115 y 122 (orden de secciones y disponible).
- Data: repositorio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA publica 3 platillos en 2 secciones.

## 7. Plan de entrega

Un PR: "feat(nv-85): menú del negocio". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
