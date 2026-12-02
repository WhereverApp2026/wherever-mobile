# NV-81 — Sin conexión: paquete del plan y sincronización

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 89_SinConexion (datos guardados y reintento). Rama `feat/nv-81-sin-conexion`. **Sin ejecutar.**

## 1. Objetivo

Que el plan del día se pueda consultar sin señal y que los cambios hechos sin red se manden al volver.

## 2. Alcance / No-alcance

### Lo que se vio

La app solo muestra el estado de sin red; no descarga `GET /planes/{id}/paquete-offline` ni usa `/sync`.

### Historias y criterios de aceptación

- [ ] El plan de hoy o mañana descarga su paquete (plan, lugares y reservas) y lo guarda cifrado.
- [ ] Sin red, 39_Plan y 26_DetReserva leen el paquete y muestran «Datos guardados» con la hora.
- [ ] Las acciones hechas sin red se encolan y se mandan con `POST /sync/pendientes`; los conflictos se muestran.
- [ ] Al volver la red, `GET /sync/cambios?desde=` actualiza lo guardado.

### No-alcance

- Mapas sin conexión.
- Chat sin conexión.

### Estados

Descargando, guardado, desactualizado, conflicto y error.

### Depende de

Ninguna; es el slice más grande de la lista.

## 3. Contratos (API y navegación)

- `GET /api/v1/planes/{id}/paquete-offline`.
- `GET /api/v1/sync/cambios`.
- `POST /api/v1/sync/pendientes`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Room: tablas del paquete y de acciones pendientes (`id_cliente`), con migración. Ver skill `05-offline-sync`.

## 5. Seguridad y privacidad

La base local se cifra; se borra al cerrar sesión o eliminar la cuenta. Los códigos de reserva no se registran.

## 6. Tests / Gates

- Unit: cola de pendientes, resolución de conflictos y ViewModel sin red.
- Data: Room en memoria y repositorio con MockWebServer.
- Security: `ArchitectureTest`, `SourceSecurityTest` y prueba de borrado al cerrar sesión.
- Teléfono: modo avión con un plan del día.

## 7. Plan de entrega

Un PR: "feat(nv-81): sin conexión: paquete del plan y sincronización". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
