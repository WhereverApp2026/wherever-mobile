# NV-73 — Negocio: cupo por hora, cobros, documentos e insignia del Sello

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 55_NegHoras (cupo por día), 57_NegCobros, 58_NegPerfil (estado de documentos) y 51_NegResenas (Sello). Rama `feat/nv-73-negocio-cupo-cobros`. **Implementada (2026-12-04)**; falta el teléfono.

## 1. Objetivo

Terminar las pantallas del negocio que hoy se ven pero no leen todos sus datos reales.

## 2. Alcance / No-alcance

### Lo que se vio

55 guarda la capacidad, pero no la tabla de cupo por hora; 57 no lista los cobros (`GET /negocios/{id}/cobros`, nv-93 del backend); 58 no muestra el estado de los documentos; la insignia del Sello no se descarga.

### Historias y criterios de aceptación

- [x] 55_NegHoras muestra y edita el cupo por día y hora con su afluencia (`GET`/`PUT /negocios/{id}/cupo` con `If-Match`). La tabla «Lugares por hora» es la del día de la semana de la fecha elegida (D-73a).
- [x] 57_NegCobros lista los cobros con anticipo, reembolsos, comisión y neto, con filtros de fechas y estado (`GET /negocios/{id}/cobros`, paginado). Va en una pantalla «Cobros» que se abre desde 57 (D-73b).
- [x] 58_NegPerfil muestra qué documentos se subieron y su estado (`GET /negocios/{id}/documentos`, solo metadatos).
- [x] Con Sello, 51_NegResenas ofrece «Descargar insignia» (`GET .../sello/insignia?formato=svg`); el SVG queda en Descargas (D-73c).

### No-alcance

- Descargar el documento en sí (la app no lo necesita).
- Reportes mensuales en PDF.

### Estados

Cargando, vacío (sin cobros, sin cupo), conflicto de versión (409) y error.

### Depende de

Cobros activos en staging para ver filas en 57 (backend nv-95 y nv-98).

## 3. Contratos (API y navegación)

- `GET` y `PUT /api/v1/negocios/{id}/cupo` (`If-Match`).
- `GET /api/v1/negocios/{id}/cobros?cursor=&limite=&desde=&hasta=&estado=`.
- `GET /api/v1/negocios/{id}/documentos`.
- `GET /api/v1/negocios/{id}/sello/insignia?formato=svg`.

Fuente: `docs/endpoints.md` del backend; copiadas a `docs/routes.md` («Contrato de cupo por hora, cobros, documentos e insignia del Sello (nv-73)»). Navegación: `BusinessChargesDestination` (interna), desde 57. Probadas contra staging el 2026-12-04 con Café Prueba QA: `cupo` 200 con `dias`/`horas` (`afluencia` puede venir nula); `cobros` 200 con `items`, `siguiente_cursor` y `totales`, y un `estado` inválido da 422; `documentos` da 5 metadatos `vigente`; `sello/insignia` da 404 porque el negocio de QA no tiene Sello.

### Decisiones

- D-73a: la tabla de cupo edita el día de la semana de la fecha elegida arriba (los mismos botones de día); al guardar se manda la lista completa de horas cuyo cupo difiere del general, como pide el `PUT`. 0 lugares = esa hora sin reservas.
- D-73b: los cobros van en una pantalla aparte («Ver cobros de reservas» en 57): 57 ya tiene saldo y depósitos, y la lista paginada con filtros no cabe ahí.
- D-73c: la insignia se guarda en Descargas con `MediaStore` (el mismo `ReportSaver` del reporte PDF de 56), sin pedir permisos ni abrir el selector de archivos.

## 4. Modelo de datos

`CapacityGridDto`, `PayoutDto`, `DocumentMetaDto` en `feature/business/data/BusinessOpsApi.kt`; dominio en `domain/BusinessOps.kt` (`HourlyCapacity`, `Charge`, `ChargePage`, `BusinessDocument`) y `BusinessOpsRepository`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño. Los montos se muestran, no se registran (`RedactedLoggingInterceptor` solo escribe método y ruta). Los documentos son solo metadatos; el archivo no se descarga. La insignia se guarda en Descargas sin permisos (D-73c).

## 6. Tests / Gates

- Unit: `CouponsAndCapacityViewModelsTest` (cupo por hora: editar, tope de 500, guardar con versión y 409), `ChargesViewModelTest` (periodos, estado, «Ver más» y errores), `BusinessProfileViewModelsTest` (documentos) y `BusinessReviewsViewModelsTest` (insignia y 404 sin Sello).
- Data: `BusinessOpsRepositoryImplTest` con MockWebServer (las cinco rutas, `If-Match` y el SVG guardado).
- Capturas: `55_neg_horas_cupo_hora`, `57_neg_cobros_lista`, `57_neg_cobros_vacio`; cambian `51_neg_resenas`, `57_neg_cobros` y `58_neg_perfil`.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: pendiente (`docs/pruebas-telefono.md` #69), Café Prueba QA contra staging.

## 7. Plan de entrega

Un PR: "feat(nv-73): negocio: cupo por hora, cobros, documentos e insignia del Sello". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-04): implementada; compuertas locales y contrato contra staging; faltan el teléfono y la revisión de Osmar (D-73a, D-73b y D-73c).
