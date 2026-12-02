# NV-75 — Invitar a un plan, abrir un plan compartido y unirse por enlace

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: InvitarPlan, 42_Compartir y 45_GrupoChat. Rama `feat/nv-75-invitar-compartir`. **Sin ejecutar.**

## 1. Objetivo

Cerrar el ciclo de compartir: hoy se genera el enlace, pero no se puede revocar, abrir dentro de la app ni usar para entrar al grupo.

## 2. Alcance / No-alcance

### Lo que se vio

La app crea el enlace (`POST /planes/{id}/compartir`) y comparte por chat, pero no usa `POST /planes/{id}/invitaciones`, `DELETE .../compartir`, `POST /planes/compartidos` ni `POST /grupos/unirse`.

### Historias y criterios de aceptación

- [ ] InvitarPlan elige amigos y manda `POST /planes/{id}/invitaciones` con `{usuarios}`.
- [ ] 42_Compartir muestra «Dejar de compartir» con enlace activo (`DELETE /planes/{id}/compartir`).
- [ ] Abrir un enlace de Wherever (`wherever://plan/{codigo}` o el enlace web) muestra la vista pública con `POST /planes/compartidos` y ofrece «Unirme» (`POST /grupos/unirse` con `{codigo}`).
- [ ] El código nunca va en la URL de la API ni en logs.

### No-alcance

- Enlaces de app verificados (App Links) con dominio propio.
- Compartir a historias de Instagram.

### Estados

Vista pública, enlace vencido o revocado, ya soy integrante, cupo lleno y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `POST /api/v1/planes/{id}/invitaciones`.
- `DELETE /api/v1/planes/{id}/compartir`.
- `POST /api/v1/planes/compartidos` con `{codigo}`.
- `POST /api/v1/grupos/unirse` con `{codigo}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`SharedPlanDto` en `feature/plans`. Sin Room.

## 5. Seguridad y privacidad

El código va en el cuerpo, nunca en la ruta (regla del backend nv-38). Se valida el esquema del enlace antes de abrir nada.

## 6. Tests / Gates

- Unit: lectura del enlace (válido, ajeno, vacío) y ViewModel de la vista pública.
- Data: repositorio con MockWebServer para las 4 rutas.
- Security: `ArchitectureTest`, `SourceSecurityTest` y prueba de que el código no aparece en logs.
- Teléfono: QA A comparte y QA B abre el enlace y se une.

## 7. Plan de entrega

Un PR: "feat(nv-75): invitar a un plan, abrir un plan compartido y unirse por enlace". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
