# NV-81 — Sin conexión: paquete del plan y sincronización

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 89_SinConexion (datos guardados y reintento). Rama `feat/nv-81-sin-conexion`.

## 1. Objetivo

Que el plan del día se pueda consultar sin señal y que los cambios hechos sin red se manden al volver.

## 2. Alcance / No-alcance

### Lo que se vio

La app solo muestra el estado de sin red; no descarga `GET /planes/{id}/paquete-offline` ni usa `/sync`.

### Historias y criterios de aceptación

- [x] El plan de hoy o mañana descarga su paquete (plan, lugares y reservas) y lo guarda cifrado (D-81a).
- [x] Sin red, 39_Plan y 26_DetReserva leen el paquete y muestran «Datos guardados» con la hora (D-81b).
- [x] Las acciones hechas sin red se encolan y se mandan con `POST /sync/pendientes`; los conflictos se muestran (D-81c, D-81d).
- [x] Al volver la red, `GET /sync/cambios?desde=` actualiza lo guardado (D-81e).

### Decisiones tomadas

- **D-81a — cuándo se baja el paquete.** Al abrir 39_Plan con red, si el plan es de hoy o de mañana en hora de México (la misma ventana del backend; fuera de ella daría 422 `fuera_de_ventana`). Se guarda con su ETag y la siguiente vez se manda `If-None-Match` (304 = sigue vigente). De las fichas solo se guarda lo que pinta la parada (nombre, giro, precio y fotos). Los paquetes de días pasados se borran al sincronizar. Vive en Room (base cifrada con SQLCipher), tablas `offline_package`, `pending_action` y `sync_state` (versión 6, `MIGRATION_5_6`).
- **D-81b — lectura sin red.** Si `GET /planes/{id}` o `GET /reservas/{id}` fallan por red o tiempo de espera, la pantalla usa el paquete y muestra «Sin conexión. Datos guardados a las HH:mm.» con «Reintentar». Otros errores (404, 403) no usan el paquete. La reserva del paquete solo se consulta: sin cambiar, cancelar, pagar ni registrar llegada, porque el paquete no trae la política ni el anticipo.
- **D-81c — qué se encola.** Sin red, en 39_Plan solo «Cambiar nombre» (`plan.editar` con `datos.nombre`) y «Quitar parada» (`parada.quitar`), con la versión del plan como `version`. El cambio se ve al instante y queda en lo guardado (al quitar una parada también se quitan sus traslados; el costo lo recalcula el servidor al sincronizar); el aviso cuenta los cambios por enviar. Lo demás (cambiar, agregar, mover, borrar o compartir) necesita red y muestra el error de siempre, porque depende de búsquedas o del recálculo del servidor.
- **D-81d — envío y conflictos.** `id_cliente` es un UUID. Cada lote lleva una acción por plan; la siguiente del mismo plan sale con la versión que devolvió la anterior. `aplicada` o `duplicada` borran la acción y guardan el plan devuelto; `conflicto` deja la copia del servidor y marca en conflicto esa y las que seguían de ese plan; `rechazada` guarda el `mensaje`. 39_Plan muestra cada una con «Entendido», que la descarta.
- **D-81e — sincronización.** `SyncWorker` de WorkManager con red como condición, reintento exponencial ante red, 5xx o 429, y un `EntryPoint` de Hilt en lugar de `hilt-work` (no se agrega librería). Se agenda al encolar y al caer al paquete sin red. Primero manda la cola; si eso sale bien, trae `GET /sync/cambios` con el cursor `siguiente` guardado, actualiza los planes guardados y borra los `borrados` de tipo `plan`. Con 410 o 422 del cursor vuelve a la descarga completa.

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
- Teléfono: modo avión con un plan del día, hecho el 2026-12-06 (`docs/pruebas-telefono.md` #76); 26_DetReserva sin red quedó sin probar en el teléfono.

Implementadas:

- Unit: `feature/plans/ui/PlansViewModelsTest` (paquete sin red con su hora, encolar renombrar y quitar, sin paquete, fuera de la ventana, conflicto con «Entendido» y recarga al sincronizar) y `feature/reservations/ui/ReservationsViewModelsTest` (reserva del paquete solo para consultar).
- Data: `integration/OfflineIntegrationTest` (ETag y 304, 422 fuera de ventana, cola en orden con la versión devuelta, conflicto y rechazo, cambios con cursor, 410 y borrados, sin red la cola espera).
- Security: `security/OfflineSecurityTest` (el código de la reserva no llega al registro; cerrar sesión borra paquetes, cola y cursor).
- Migración: `androidTest/.../core/database/MigrationTest.migration5To6AddsOfflineTablesAndKeepsMessages`.
- Capturas: `89_sin_conexion_plan_*`.

## 7. Plan de entrega

Un PR: "feat(nv-81): sin conexión: paquete del plan y sincronización". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Diego, 2026-12-06): implementada, compuertas locales, contrato revisado contra staging y probada en el teléfono (salvo 26_DetReserva sin red); falta la firma de Osmar.
