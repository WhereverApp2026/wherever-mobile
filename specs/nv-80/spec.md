# NV-80 — Datos personales: cambiar el teléfono

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 84_DatosPers (teléfono). Rama `feat/nv-80-telefono`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario agregue o cambie su teléfono desde 84_DatosPers.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene `PUT /usuarios/yo/telefono` (formato E.164, se guarda solo su HMAC) y la app no lo usa.

### Historias y criterios de aceptación

- [ ] 84_DatosPers abre una hoja con lada de país y número; la app quita espacios y guiones antes de mandar.
- [ ] Número repetido (409) y formato inválido (422) muestran su texto.

### No-alcance

- Verificar el teléfono con SMS.
- Buscar amigos por agenda (07_EncuentraAmigos).

### Estados

Editando, guardando, repetido, inválido y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `PUT /api/v1/usuarios/yo/telefono` con `{telefono}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Sin Room; el número no se guarda en el teléfono.

## 5. Seguridad y privacidad

El número es dato personal: no se registra en logs ni en analítica.

## 6. Tests / Gates

- Unit: normalización a E.164 y ViewModel.
- Data: `UsersRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest`, `SourceSecurityTest` y prueba de que el número no aparece en logs.
- Teléfono: QA A cambia su número.

## 7. Plan de entrega

Un PR: "feat(nv-80): datos personales: cambiar el teléfono". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
