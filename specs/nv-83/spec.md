# NV-83 — Recuerdo del plan y editar o borrar momentos y postales

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 73_Album, 74_RecPlan y 75_PostalVer (eliminar). Rama `feat/nv-83-recuerdo-plan`. **Implementada el 2026-12-04.**

## 1. Objetivo

Que el usuario genere el recuerdo de un plan pasado y administre lo que publicó.

## 2. Alcance / No-alcance

### Lo que se vio

La app lista recuerdos, pero no genera ni borra el de un plan (`GET`/`POST /planes/{id}/recuerdo`, `DELETE /recuerdos/{id}`), ni edita o borra momentos (`PATCH`/`DELETE /momentos/{id}`) o postales (`PATCH /postales/{id}`).

### Historias y criterios de aceptación

- [x] En un plan pasado (39_Plan), «Crear recuerdo» genera el recuerdo y abre 74_RecPlan; si ya existe, el botón dice «Actualizar recuerdo» y lo regenera.
- [x] 74_RecPlan permite borrar el recuerdo con confirmación (las postales se quedan).
- [x] Mis momentos (17_PostDetalle propio) tienen «Editar texto» y «Borrar»; 75_PostalVer edita el texto. **El estilo no** (D-83a).

**D-83a (propuesta, la decide Osmar):** cambiar el estilo de una postal es subir otra imagen (`imagen_id`) dibujada sobre la foto original, y la app no guarda la foto original: solo la imagen ya publicada, que trae el marco del estilo anterior. Redibujar encima pondría dos marcos. Por eso 75_PostalVer edita solo el texto; para otro estilo se toma otra postal. Si se quiere, una spec posterior guarda la foto original (o pide al backend la imagen sin marco).

**D-83b (tras el teléfono, 2026-12-04):** si la API rechaza el texto nuevo (422, p. ej. moderación con `campos[texto]`), el motivo sale debajo del campo en el diálogo de «Editar texto» del momento y de la postal, y el diálogo se queda abierto; antes salía «Datos inválidos» detrás del diálogo. El momento propio dice «Compartiste un momento» / «Estuviste aquí» con «Tú» en la foto, no «Tu amigo…».

**Depende del backend:** abrir el momento propio desde Perfil → Publicaciones. Ese tab lista postales (`GET /postales`, sin id del momento) y `GET /personas/{id}/momentos` da 404 con la cuenta propia; hoy el momento propio se abre desde Avisos. Hace falta `momento_id` en la postal o una lista de momentos propios.

### No-alcance

- Video del recuerdo.

### Estados

Generando, sin recuerdo (404), borrado y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET` y `POST /api/v1/planes/{id}/recuerdo`; `DELETE /api/v1/recuerdos/{id}`.
- `PATCH` y `DELETE /api/v1/momentos/{id}`; `PATCH /api/v1/postales/{id}`.

Fuente: `docs/endpoints.md` del backend; copiadas en `docs/routes.md` («Contrato del recuerdo del plan y editar o borrar momentos y postales»). Navegación: `AlbumRoute(byPlan)` (antes `data object`).

Visto en staging (2026-12-04, QA A): `POST /planes/{id}/recuerdo` con `{}` da 201 y al repetir 200 con el mismo id; plan próximo = 422 «el plan aún no ha pasado»; `DELETE /recuerdos/{id}` = 204; `GET /planes/{id}/recuerdo` sin recuerdo = 404; el momento trae `version` y `ETag: "1"`.

## 4. Modelo de datos

Se reutilizan los DTO de recuerdo, momento y postal. Sin Room.

## 5. Seguridad y privacidad

Solo el autor edita o borra; el texto editado pasa por la moderación del servidor.

## 6. Tests / Gates

- Unit: ViewModels de recuerdo y de edición.
- Data: `MemoriesRepositoryImplTest` y repositorio social con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA A con un plan pasado.

Archivos reales:

- Unit: `PlansViewModelsTest` (plan pasado o no, crear, actualizar y error), `MemoriesViewModelsTest` (borrar recuerdo, abrir en «Por plan», editar texto de la postal y 409), `FeedViewModelsTest` (editar y borrar el momento propio, ajeno sin acciones, 409 y texto rechazado con el motivo en el diálogo); `MemoriesViewModelsTest` también cubre el texto de la postal rechazado.
- Data: `MemoriesRepositoryImplTest` (recuerdo 404 = null, `{}`, 422, borrar, `PATCH` de la postal) y `FeedIntegrationTest` (`PATCH`/`DELETE /momentos/{id}` con `If-Match`).
- Capturas en `ScreenshotTest`: `17_post_detalle_propio` nueva; `74_rec_plan` y `75_postal_ver` (y sus variantes) cambian por los enlaces nuevos.
- Teléfono: pendiente (`docs/pruebas-telefono.md` #66).

## 7. Plan de entrega

Un PR: "feat(nv-83): recuerdo del plan y editar o borrar momentos y postales". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-04): implementada; compuertas locales y contrato contra staging; faltan el teléfono, decidir D-83a y la revisión de Osmar.
