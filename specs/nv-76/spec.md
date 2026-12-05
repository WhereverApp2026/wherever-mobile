# NV-76 — Votaciones: crear y «Falta tu voto»

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 48_Votar, 11_InicioAmigos (votación) y 45_GrupoChat. Rama `feat/nv-76-votaciones`. **Implementada y probada en el teléfono el 2026-12-05 (Diego, `docs/pruebas-telefono.md` #73).**

## 1. Objetivo

Que el organizador proponga una votación de lugar y que cada integrante vea las votaciones que le faltan.

## 2. Alcance / No-alcance

### Lo que se vio

La app vota y cierra (`PUT .../voto`, `POST .../cerrar`), pero no crea votaciones ni lista las pendientes.

### Historias y criterios de aceptación

- [x] Desde 46_Grupo (Votaciones → 48_Votar → «Proponer votación»), el organizador elige una parada, 2 o 3 lugares y la hora de cierre (5 min a 7 días) y manda `POST /grupos/{id}/votaciones` (`CreateVoteRoute`, D-76a, D-76b).
- [x] 11_InicioAmigos muestra «Falta tu voto» con `GET /votaciones/pendientes` y abre 48_Votar.
- [x] Al cerrar, si la votación cambió la parada, el plan se recarga: 46_Grupo ya se releía al volver; ahora también 48_Votar y el plan fijado de 45_GrupoChat (D-76c).

### Decisiones tomadas

- **D-76a — opciones = lugar actual + 1 o 2 alternativas.** La API pide 2 o 3 negocios y, en empate, gana la primera opción. La app manda siempre el lugar actual de la parada primero, así un empate (o nadie vota) deja la parada como estaba. Las propuestas salen de `GET /planes/{id}/paradas/{parada}/alternativas` (hasta 3, del mismo giro y precio parecido); sin alternativas la pantalla dice que no hay lugares que proponer y sugiere otra parada. Buscar por nombre queda fuera.
- **D-76b — cierre con 4 chips.** «En 30 min», «En 2 horas» (elegido de inicio), «En 1 día» y «En 3 días», todos dentro de 5 min a 7 días. La hora se calcula con el reloj inyectado y se manda en UTC sin fracciones de segundo (como 47_PuntoMedio, nv-25). Si el reloj del teléfono está mal y la API responde 422, se muestra el mensaje de `cierra_en`.
- **D-76c — entrada desde 48_Votar.** «Proponer votación» va al final de 48_Votar, solo para el organizador (también con la lista vacía, cuyo texto ya lo invitaba). 46_Grupo ya abre 48_Votar, así que no se agrega otro botón; 45_GrupoChat llega por el encabezado del grupo. 48_Votar y 45_GrupoChat se releen al volver.
- **D-76d — errores.** 409 = «Ya hay una votación abierta en esa parada»; 403 = «Solo quien organiza…»; 422 = el mensaje del campo. Quien no organiza ni ve el formulario (se lee `mi_rol` del grupo antes de pedir el plan).
- Sin Figma en la sesión: la pantalla usa los componentes del sistema de diseño (`SelectChip`, `SurfaceCard`, `PlaceAvatar` de 39_Plan) y se revisa con Jorge.

### No-alcance

- Votaciones de fecha u hora.

### Estados

Creando, sin lugares que proponer, plan sin paradas, no soy organizador, cierre inválido (422), ya hay una abierta (409), sin pendientes (no se muestra la tarjeta) y error (con «Reintentar»; si falla «Falta tu voto», el feed sigue).

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `POST /api/v1/grupos/{id}/votaciones`.
- `GET /api/v1/votaciones/pendientes`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutiliza `VoteDto`; nuevos `NewVoteDto`, `PendingVoteDto` y `PendingVoteListDto` en `feature/groups/data/GroupsApi.kt`; dominio `NewVote` y `PendingVote` en `feature/groups/domain/Groups.kt` (`VotesRepository.propose` y `pending`). Pantalla `CreateVoteScreen` y `CreateVoteViewModel` en `feature/groups/ui`; «Falta tu voto» en `feature/feed/ui/PendingVoteCard.kt`. Sin Room.

## 5. Seguridad y privacidad

La API no dice quién votó qué; la app tampoco lo infiere. Solo integrantes del grupo (sin serlo, 404). Nada de votaciones va a logs (`GroupsSecurityTest`).

## 6. Tests / Gates

- Unit: `feature/groups/ui/CreateVoteViewModelTest` (cuerpo con el lugar actual primero y el cierre sin fracciones, máximo 2 propuestas, cambiar de parada, sin alternativas, no organizador, 409/403/422, reintentar) y «Falta tu voto» en `feature/feed/ui/FeedViewModelsTest`.
- Data: `integration/GroupsIntegrationTest` con MockWebServer (crear con su cuerpo y 409/403/422; pendientes).
- Security: `ArchitectureTest`, `SourceSecurityTest` y `security/GroupsSecurityTest` (no se lee quién votó qué ni se registra en logs).
- Capturas: `48_proponer_votacion`, `48_proponer_sin_lugares`, `11_falta_tu_voto` y `48_votar` con «Proponer votación» (claro, oscuro, chica con letra grande).
- Contrato probado contra staging el 2026-12-05 con el plan desechable de QA B: alternativas 200, una opción 422, cierre a 2 min 422 con el mensaje de `cierra_en`, sin ser integrante 404, crear 201, repetida 409, pendientes con el grupo, cerrar 200 (ganó la actual, `aplicada: true`) y la pendiente desaparece.
- Teléfono (2026-12-05, Samsung SM-A346M): grupo de QA B y C, recorrido completo (`docs/pruebas-telefono.md` #73).

## 7. Plan de entrega

Un PR: "feat(nv-76): votaciones: crear y «Falta tu voto»". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [x] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Diego, 2026-12-05): implementada, probada contra staging y en el teléfono; falta la firma de Osmar.
