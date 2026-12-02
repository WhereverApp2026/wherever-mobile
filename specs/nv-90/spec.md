# NV-90 — Dispositivos: avisos por canal y quitar un teléfono

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo: sin frame en Figma.** Frames: Ninguno; se agrega a 85_Ajustes. Rama `feat/nv-90-dispositivos`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario elija qué avisos recibe en cada teléfono y quite un teléfono viejo de su cuenta.

## 2. Alcance / No-alcance

### Lo que se vio

La app registra el token (`PUT /dispositivos`), pero no usa `PUT /dispositivos/{id}` (`canales_activos`) ni `DELETE /dispositivos/{id}`.

### Historias y criterios de aceptación

- [ ] 85_Ajustes › Notificaciones: interruptores por canal (`reservas`, `cupones`, `grupos`, `resenas`, `promociones`).
- [ ] «Mis dispositivos» lista los teléfonos y permite quitar uno.

### No-alcance

- Horario de silencio.

### Estados

Guardando, error y sin red.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `PUT /api/v1/dispositivos/{id}` con `{canales_activos}`.
- `DELETE /api/v1/dispositivos/{id}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`DeviceDto`. Sin Room.

## 5. Seguridad y privacidad

El token de FCM no se muestra ni se registra.

## 6. Tests / Gates

- Unit: ViewModel de canales y de quitar.
- Data: `DevicesRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: apagar `promociones` y comprobar que no llega.

## 7. Plan de entrega

Un PR: "feat(nv-90): dispositivos: avisos por canal y quitar un teléfono". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
