# NV-77 — Perfil de otra persona: momentos, planes, reseñas e insignias

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 26_PerfilAmigo y sus variantes `PerfilAmigo · *`. Rama `feat/nv-77-perfil-persona`. **Implementada y probada en el teléfono el 2026-12-05 (Diego, `docs/pruebas-telefono.md` #74).**

## 1. Objetivo

Que las pestañas del perfil de un amigo muestren su contenido real, no solo los contadores.

## 2. Alcance / No-alcance

### Lo que se vio

La app usa `GET /personas/{id}`, pero no `.../momentos`, `.../planes`, `.../resenas` ni `.../insignias`.

### Historias y criterios de aceptación

- [x] Las pestañas de 26_PerfilAmigo (Momentos, Planes y Reseñas) cargan cada lista paginada, con contadores y descripción arriba.
- [x] Las insignias destacadas abren la lista completa de insignias ganadas (D-77b).
- [x] Una cuenta privada muestra el estado vacío con candado, sin pedir las listas (D-77a). «Sin amistad» no basta: la API decide por la `actividad` de la persona y manda los contadores en nulo.

### Decisiones tomadas

- **D-77a — qué es privado.** La API no manda un campo «privado»: con `actividad` cerrada a quien mira, los tres contadores llegan en `null` y la app no pide ninguna lista («Esta persona no comparte su actividad contigo»). Con `compartir_planes` o `compartir_resenas` apagado solo ese contador llega en `null` y solo esa pestaña muestra el candado. Momentos no tiene contador: si no se comparten postales la lista llega vacía y sale el vacío normal. Si el perfil cambia (p. ej. al volverse amigos y releerse), las pestañas empiezan de cero.
- **D-77b — insignias.** La fila muestra las destacadas (hasta 3) y «+N» con `insignias_total`; tocarla abre una hoja con todas las ganadas (`GET .../insignias`), pedida una sola vez. Sin destacadas no hay fila.
- **D-77c — a dónde lleva cada cosa.** Momento → 17_PostDetalle; plan → 29_PlanAmigo (solo son planes públicos); reseña → ficha del lugar. Bloqueo, cuenta borrada o id que no existe siguen siendo «Persona no encontrada» (404 del perfil).
- **D-77d — ViewModel aparte.** Las pestañas viven en `PersonTabsViewModel` para no mezclar la paginación con las acciones de amistad de `PersonViewModel`; arranca cuando llega el perfil.
- Sin Figma en la sesión: se usan los componentes del perfil propio (`SegmentedControl`, `ProfileGrid`, contadores y chips de insignias) y se revisa con Jorge.

### No-alcance

- Editar o reportar contenido ajeno desde el perfil.

### Estados

Cargando, vacío por pestaña, privado (todo o una pestaña), bloqueado o borrado (404 del perfil), error por pestaña con «Reintentar» y «Ver más».

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/personas/{id}/momentos`, `/planes`, `/resenas` e `/insignias`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Momentos reutilizan `MomentPageDto` del feed; nuevos `PersonCountersDto`, `PersonBadgeDto`, `PersonPlanDto` y `PersonReviewDto` en `feature/friends/data/PersonProfileApi.kt` (con `PersonProfileRepositoryImpl`); dominio en `feature/friends/domain/PersonProfile.kt`; `PersonDetail` suma descripción, contadores e insignias. UI en `feature/friends/ui/PersonTabs.kt` y `PersonTabsViewModel.kt`. Sin Room.

## 5. Seguridad y privacidad

La API filtra por privacidad y bloqueo; la app no guarda el contenido ajeno ni lo registra, y no lee correo, teléfono, código de amigo ni ubicación (`PersonProfileSecurityTest`).

## 6. Tests / Gates

- Unit: `feature/friends/ui/PersonTabsViewModelTest` (nada antes del perfil, una carga por pestaña, «Ver más», privado sin listas, una pestaña privada, error y reintentar, reinicio al cambiar la privacidad, insignias una vez).
- Data: `integration/PersonProfileIntegrationTest` con MockWebServer y respuestas reales de staging (perfil, contadores nulos, las 3 listas con cursor, insignias y 404).
- Security: `ArchitectureTest`, `SourceSecurityTest` y `security/PersonProfileSecurityTest`.
- Capturas: `26_perfil_amigo_planes`, `26_perfil_amigo_resenas` y `26_perfil_amigo_privado` (claro, oscuro, chica con letra grande).
- Contrato visto en staging el 2026-12-05: QA A mira a QA B (amigos), perfil con contadores 3/3/2 y 3 insignias, las tres listas con datos y `siguiente_cursor: ""` en la última página.
- Teléfono (2026-12-05, Samsung SM-A346M): QA A ve el perfil de QA B, sus 3 pestañas, la hoja de insignias y los dos casos privados (`docs/pruebas-telefono.md` #74).

## 7. Plan de entrega

Un PR: "feat(nv-77): perfil de otra persona: momentos, planes, reseñas e insignias". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [x] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Diego, 2026-12-05): implementada, vista contra staging y probada en el teléfono; falta la firma de Osmar.
