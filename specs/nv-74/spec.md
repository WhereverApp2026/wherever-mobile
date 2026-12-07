# NV-74 — Planes de amigos: lista, me gusta, comentarios y salir de «me apunto»

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 11_InicioAmigos (plan de amigos), 39_Plan (comentarios), 29_PlanAmigo, `PlanAmigo · Domingo de jardín` y 14_MeApunto. Rama `feat/nv-74-planes-amigos-social`.

## 1. Objetivo

Que los planes de amigos tengan la misma vida social que los momentos y que unirse a un plan tenga vuelta atrás.

## 2. Alcance / No-alcance

### Lo que se vio

La app usa me gusta, comentarios y reacciones de momentos, pero no los de planes; no lista `GET /planes/amigos` ni permite salir de «me apunto». El backend ya manda `plan_id` en momentos (nv-97).

### Historias y criterios de aceptación

- [x] 11_InicioAmigos muestra los planes de amigos con `GET /planes/amigos` (paginado): ya los mostraba nv-17; se agrega «Ver más planes» y el conteo de me gusta y comentarios en la publicación.
- [x] 29_PlanAmigo y 39_Plan tienen me gusta (`PUT`/`DELETE /planes/{id}/me-gusta`), comentarios (`GET`/`POST .../comentarios`) y reacciones (`GET .../reacciones`), con los mismos componentes que los momentos.
- [x] Quien se apuntó ve «Ya no voy» (`DELETE /planes/{id}/me-apunto`) en 29_PlanAmigo, con confirmación; el organizador no (la API responde 409 y la app lo explica).
- [x] Un momento con `plan_id` abre 29_PlanAmigo (ya lo hacía nv-17).

**D-74a:** `GET /planes/{id}` no dice si yo di me gusta ni si voy. Se lee de `GET /planes/{id}/reacciones?pestana=todos`, donde la API me marca con `relacion: yo` (`me_gusta` y `va`). Los momentos siguen con la pestaña `me_gusta`.

**D-74b:** «Ya no voy» va solo en 29_PlanAmigo, que es donde se apunta. En 39_Plan un integrante no ve el botón (hoy 39_Plan es del dueño); si se quiere ahí, es otra spec.

### No-alcance

- Hacer «mi versión» de un plan (ya existe).
- Notificaciones nuevas.

### Estados

Cargando, vacío, error, sin red y límite de peticiones (429).

### Depende de

Backend nv-97 (`plan_id` en momentos), ya en staging.

## 3. Contratos (API y navegación)

- `GET /api/v1/planes/amigos`.
- `PUT` y `DELETE /api/v1/planes/{id}/me-gusta`; `GET` y `POST /api/v1/planes/{id}/comentarios`; `GET /api/v1/planes/{id}/reacciones`.
- `DELETE /api/v1/planes/{id}/me-apunto`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutilizan los DTO sociales de momentos con un tipo de objeto `plan`. Sin Room.

## 5. Seguridad y privacidad

La API decide quién ve cada plan; la app no muestra planes privados aunque reciba el id. Comentarios pasan por la moderación del servidor.

## 6. Tests / Gates

- Unit: ViewModels de lista y del detalle social del plan.
- Implementado (2026-12-04): Unit `PlanSocialViewModelTest` y `FeedViewModelsTest` (ya no voy, organizador 409, sin apuntarse, ver más planes); Data `MomentSocialIntegrationTest` (rutas de planes) y `FeedIntegrationTest` (`DELETE me-apunto` y 409); contrato probado contra staging con QA A, QA B y QA C sobre un plan desechable.
- Data: repositorio social con MockWebServer para las rutas de planes.
- Security: `ArchitectureTest` y `SourceSecurityTest`; un plan privado ajeno da 404 y la app lo muestra como no disponible.
- Teléfono (2026-12-05, Samsung SM-A346M): QA A, B y C con el plan desechable (`docs/pruebas-telefono.md` #70).

## 7. Plan de entrega

Un PR: "feat(nv-74): planes de amigos: lista, me gusta, comentarios y salir de «me apunto»". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-04, Diego): implementada; compuertas locales y contrato contra staging; probada en el teléfono el 2026-12-05 (`docs/pruebas-telefono.md` #70); falta la revisión de Osmar (D-74a y D-74b).
