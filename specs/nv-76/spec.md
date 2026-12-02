# NV-76 — Votaciones: crear y «Falta tu voto»

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 48_Votar, 11_InicioAmigos (votación) y 45_GrupoChat. Rama `feat/nv-76-votaciones`. **Sin ejecutar.**

## 1. Objetivo

Que el organizador proponga una votación de lugar y que cada integrante vea las votaciones que le faltan.

## 2. Alcance / No-alcance

### Lo que se vio

La app vota y cierra (`PUT .../voto`, `POST .../cerrar`), pero no crea votaciones ni lista las pendientes.

### Historias y criterios de aceptación

- [ ] Desde 46_Grupo o 45_GrupoChat, el organizador elige una parada, 2 o 3 lugares y la hora de cierre (5 min a 7 días) y manda `POST /grupos/{id}/votaciones`.
- [ ] 11_InicioAmigos muestra «Falta tu voto» con `GET /votaciones/pendientes` y abre 48_Votar.
- [ ] Al cerrar, si la votación cambió la parada, el plan se recarga.

### No-alcance

- Votaciones de fecha u hora.

### Estados

Creando, sin lugares que proponer, cierre inválido (422), sin pendientes y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `POST /api/v1/grupos/{id}/votaciones`.
- `GET /api/v1/votaciones/pendientes`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutiliza `VoteDto`; nuevo `PendingVoteDto`. Sin Room.

## 5. Seguridad y privacidad

La API no dice quién votó qué; la app tampoco lo infiere. Solo integrantes del grupo.

## 6. Tests / Gates

- Unit: ViewModel de crear votación (validación de opciones y cierre) y pendientes.
- Data: `GroupsRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: grupo de QA A, B y C.

## 7. Plan de entrega

Un PR: "feat(nv-76): votaciones: crear y «Falta tu voto»". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
