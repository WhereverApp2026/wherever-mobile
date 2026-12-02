# NV-71 — Correcciones: rutas de comerciante y check-in desde la reserva

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 26_DetReserva y 33_Detalle (acción «Registrar llegada»); 48_NegPanel (solo comerciante). Rama `feat/nv-71-correcciones-rol-checkin`. **Sin ejecutar.**

## 1. Objetivo

Quitar dos fallas que se vieron al comparar rutas: la app pide rutas de comerciante con cuentas que no lo son (403) y «Registrar llegada» solo se abre desde un plan.

## 2. Alcance / No-alcance

### Lo que se vio

`GET /negocios/mios` y `POST /usuarios/yo/modo` se llaman también con cuentas de consumidor y la API responde 403. El reporte también menciona un 405 en `GET /usuarios/yo/privacidad`, pero la app solo usa `PATCH` (que existe): se confirma en teléfono antes de tocar algo.

### Historias y criterios de aceptación

- [ ] La app solo pide `/negocios/mios` y `/usuarios/yo/modo` si el rol de la sesión es `comerciante`; para los demás, el acceso al modo negocio lleva al alta (42_NegCuenta).
- [ ] 26_DetReserva muestra «Registrar llegada» el día de la reserva y abre el check-in (código del mostrador o ubicación).
- [ ] 33_Detalle muestra la misma acción si tengo una reserva para hoy en ese lugar.
- [ ] Se revisa en teléfono si aparece algún 405 de privacidad; si no aparece, se cierra como no reproducible.

### No-alcance

- Cambiar la regla de 100 m del check-in por ubicación (D-30g).

### Estados

Sin cambios de pantalla; la acción solo aparece cuando aplica.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- Sin rutas nuevas: `GET /negocios/mios`, `POST /usuarios/yo/modo` y las de check-in ya existentes.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Sin cambios; se usa el rol de la sesión.

## 5. Seguridad y privacidad

Menos llamadas con 403 en los registros; la decisión de rol se toma con el token, no con datos guardados a mano.

## 6. Tests / Gates

- Unit: con rol consumidor no se piden las rutas de comerciante; la acción de llegada aparece solo el día de la reserva.
- Data: sin cambios de contrato; repositorios de negocio verdes.
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes.
- Teléfono: cuenta QA consumidora sin 403 en el registro de staging.

## 7. Plan de entrega

Un PR: "feat(nv-71): correcciones: rutas de comerciante y check-in desde la reserva". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
