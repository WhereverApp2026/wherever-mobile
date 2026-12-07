# NV-79 — Cupones del cliente: guardar, quitar y cupones cerca

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 29_Cupones, 47_DetCupon y 31_Filtros (filtro de cupón). Rama `feat/nv-79-cupones-cliente`. **Implementada (2026-12-04) y probada en teléfono (#80, 2026-12-07).**

## 1. Objetivo

Que el cliente guarde un cupón en su cartera, lo quite y descubra cupones cerca.

## 2. Alcance / No-alcance

### Lo que se vio

- La app lista la cartera y canjea, pero no guarda (`POST /cupones/{id}/guardar`), no quita (`DELETE /mis-cupones/{id}`) ni usa `GET /cupones/cerca`. De las 13 rutas de cupones del backend, la app usaba 10.
- Hoy ninguna pantalla muestra un cupón público sin guardar: la ficha del lugar no tiene cupones y 47_DetCupon solo abre cupones de la cartera. «Cerca de ti» es la única forma de descubrirlos.
- La API no restaura un cupón quitado: un `DELETE` no se deshace.

### Historias y criterios de aceptación

- [x] La pestaña «Disponibles» de 29_Cupones tiene la sección «Cerca de ti» con `GET /cupones/cerca` (5 km, la ubicación del momento): cada boleto dice el negocio y la distancia, y ofrece «Guardar» (D-79a, D-79c).
- [x] «Guardar» (`POST /cupones/{id}/guardar`) pasa el cupón a la cartera y lo saca de «Cerca de ti». `ya_guardado` (409) cuenta como guardado. Agotado (otro 409) avisa «Este cupón ya se agotó» y lo saca de la lista.
- [x] Un cupón que ya está en la cartera no aparece en «Cerca de ti». Si se quita de la cartera, vuelve a aparecer ahí (visto en el Samsung el 2026-12-04: antes no volvía).
- [x] Sin permiso de ubicación o sin posición, «Cerca de ti» no aparece; con la ubicación y sin cupones cerca dice «No hay cupones cerca por ahora». Un error de «Cerca de ti» no tapa la cartera.
- [x] En «Disponibles», cada cupón tiene «Quitar». Lo saca de la lista al momento con un aviso «Cupón quitado» y «Deshacer» durante 5 s; el aviso cierra cualquier otro y sale de inmediato (antes quedaba en cola tras «Cupón guardado» y casi no se veía); al vencer se manda `DELETE /mis-cupones/{id}` (D-79b). Si el `DELETE` falla, el cupón vuelve a la lista con el error.

### Decisiones

- **D-79a — «Guardar» en la tarjeta de «Cerca de ti», no en 47.** La spec pedía «Guardar» en 47_DetCupon de un cupón público, pero ninguna pantalla abre un cupón público sin guardar. Abrirlo pediría una ruta nueva (`GET /cupones/{id}` como detalle); se deja para cuando la ficha del lugar muestre cupones. 47 sigue siendo el detalle de la cartera.
- **D-79b — Deshacer antes del `DELETE`.** Como en Mis reseñas (D-32a): la API no restaura, así que se espera 5 s antes de borrar. La espera corre en el alcance de la app: si se sale de la pantalla, el borrado se manda igual.
- **D-79c — ubicación sin pedir permiso aquí.** «Cerca de ti» usa la ubicación solo si ya hay permiso (la aproximada basta). 29_Cupones no pide el permiso: la pantalla sirve sin él (AGENTS §6). La posición va en la petición y no se guarda.

### No-alcance

- Compartir cupones.
- Detalle de un cupón público sin guardar (ver D-79a) y filtrar «Cerca de ti» por categoría.
- Paginación de «Cerca de ti»: la primera página (hasta 20).

### Estados

«Cerca de ti»: oculta (sin ubicación), cargando, con cupones, vacía y error. Cartera: guardado (cupón nuevo arriba), quitado con «Deshacer» y error al quitar.

### Depende de

nv-29 (en `main`).

## 3. Contratos (API y navegación)

Copiados en `docs/routes.md` («Contrato de guardar, quitar y cupones cerca»):

- `POST /api/v1/cupones/{id}/guardar` → 201 cupón de la cartera; ya guardado = 409 `ya_guardado`; agotado = 409. Límite 30/h.
- `DELETE /api/v1/mis-cupones/{id}` → 204.
- `GET /api/v1/cupones/cerca?lat=&lng=&radio_km=&limite=` → `PageResult` de cupones públicos con `distancia_m`, del más cercano al más lejano. Sin sesión.

Sin rutas de navegación nuevas.

## 4. Modelo de datos

Sin Room. `NearbyCoupon` (cupón público con distancia) en `feature/coupons/domain`; el guardado devuelve un `WalletCoupon` (se reutiliza `WalletCouponDto`).

## 5. Seguridad y privacidad

- La ubicación solo se usa en la petición de «Cerca de ti» y no se guarda ni se registra (D-79c).
- `GET /cupones/cerca` no necesita sesión; las demás van con el token como siempre.

## 6. Tests / Gates

- Unit: `CouponsViewModelTest`: «Cerca de ti» oculta sin ubicación, con cupones y vacía; quita de la lista los ya guardados; un cupón guardado y quitado vuelve a «Cerca de ti»; guardar, `ya_guardado` y agotado; quitar, deshacer y `DELETE` al vencer; error al quitar.
- Data: `CouponRepositoryImplTest` con MockWebServer: `cerca` con lat, lng y radio; guardar (201, `ya_guardado`, agotado); `DELETE`.
- UI: capturas `29_cupones` (con «Quitar») y `29_cupones_cerca`. Con letra grande, las acciones del boleto van en su propia fila.
- Security: `ArchitectureTest` y `SourceSecurityTest`; la posición no sale en logs.
- Teléfono: QA B en Tula con cupones de Café Prueba QA: verlos en «Cerca de ti», guardar uno, quitarlo con «Deshacer» y quitarlo de verdad.

## 7. Plan de entrega

Un PR: "feat(nv-79): cupones del cliente: guardar, quitar y cupones cerca". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-07): compuertas locales verdes con `main` mezclado y probada en el Samsung SM-A315G (`docs/pruebas-telefono.md` #80). Falta la firma de Osmar, en especial D-79a, que se aparta de la spec original.
