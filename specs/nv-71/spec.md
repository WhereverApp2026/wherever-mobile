# NV-71 — Correcciones: rutas de comerciante y check-in desde la reserva

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 26_DetReserva y 33_Detalle (acción «Registrar llegada»); 48_NegPanel (solo comerciante). Rama `feat/nv-71-correcciones-rol-checkin`. Implementada el 2026-12-02 (Borre).

## 1. Objetivo

Quitar dos fallas que se vieron al comparar rutas: la app pide rutas de comerciante con cuentas que no lo son (403) y «Registrar llegada» solo se abre desde un plan.

## 2. Alcance / No-alcance

### Lo que se vio

`GET /negocios/mios` y `POST /usuarios/yo/modo` se llaman también con cuentas de consumidor y la API responde 403. El reporte también menciona un 405 en `GET /usuarios/yo/privacidad`, pero la app solo usa `PATCH` (que existe): se confirma en teléfono antes de tocar algo.

### Historias y criterios de aceptación

- [x] La app solo pide `/negocios/mios` (alta) y `/usuarios/yo/modo` (entrar al modo negocio) si el token trae el rol `comerciante`; para los demás, el acceso al modo negocio lleva al alta (42_NegCuenta) sin llamar a la API (D-71b).
- [x] 26_DetReserva muestra «Registrar llegada» el día de la reserva (D-71a) y abre el check-in (`ArrivalRoute` sin plan: código del mostrador o ubicación).
- [x] 33_Detalle muestra la misma acción si tengo una reserva para hoy en ese lugar (D-71c).
- [x] Se revisa en teléfono si aparece algún 405 de privacidad; si no aparece, se cierra como no reproducible. **No aparece** (`PATCH /usuarios/yo/privacidad` 200, `docs/pruebas-telefono.md` #54): cerrado como no reproducible.

### Decisiones

- **D-71a — cuándo aparece «Registrar llegada».** Reserva `pendiente` o `confirmada` cuya fecha, en la zona del teléfono, es hoy. No aparece si está `bloqueada` (primero se paga el anticipo; su botón principal es «Pagar anticipo»), cancelada, vencida, `asistio` (el negocio ya marcó la llegada) o `no_asistio`. Se ofrece todo el día, no solo cerca de la hora: el check-in revisa la distancia (D-30g).
- **D-71b — el rol sale del token.** El backend firma `roles` en el access token (`middleware.Claims`). La app lee ese claim del token que ya guarda cifrado (`TokenSessionRoles`, sin verificar la firma, que verifica la API) y no guarda nada aparte. Sin el rol, `enterBusinessMode()` responde `Forbidden` y `mine()` lista vacía sin llamar, igual que con el 403 de antes. Se conserva el manejo del 403 por si el token cambia. Queda igual que antes: justo después de `POST /negocios` el token aún no trae el rol (`requiere_refresh`) hasta que se renueva.
- **D-71c — reservas de hoy en la ficha.** `GET /reservas?cuando=proximas` solo trae las de hora futura: una de las 13:00 pasa a `pasadas` a las 13:01. La ficha pide la primera página de las dos (en paralelo) y busca una de este lugar que cumpla D-71a. Si alguna falla, la acción no aparece y la ficha sigue igual.

### No-alcance

- Cambiar la regla de 100 m del check-in por ubicación (D-30g).
- Renovar el token al recibir `requiere_refresh` (red y sesión son de `core`).

### Estados

Sin cambios de pantalla; la acción solo aparece cuando aplica.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- Sin rutas nuevas de API: `GET /negocios/mios`, `POST /usuarios/yo/modo`, `GET /reservas?cuando=proximas|pasadas` y las de check-in ya existentes.
- Navegación: `ReservationRoute` y `PlaceRoute` abren `ArrivalRoute(placeId, placeName)` sin plan (`docs/routes.md`).

## 4. Modelo de datos

Sin cambios; se usa el rol del token. `Reservation.canRegisterArrival(clock)` en el dominio de reservas.

## 5. Seguridad y privacidad

Menos llamadas con 403 en los registros; la decisión de rol se toma con el token, no con datos guardados a mano. El token no sale de `TokenStore` ni se registra.

## 6. Tests / Gates

- Unit: `TokenSessionRolesTest` (comerciante, consumidor, token ilegible); `ReservationsViewModelsTest` (hoy confirmada sí; otro día, apartada, cancelada o `asistio` no; al cancelar desaparece); `PlacesViewModelsTest` (hoy en próximas, hoy ya pasada, otro lugar, otro día o cancelada).
- Data: `BusinessHomeRepositoryImplTest` y `BusinessOnboardingRepositoryImplTest`: sin el rol no hay ninguna petición a MockWebServer; con el rol y un 403 sigue igual.
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes.
- Teléfono: cuenta QA consumidora sin 403 en el registro de staging; «Registrar llegada» desde una reserva de hoy.

## 7. Plan de entrega

Un PR: "feat(nv-71): correcciones: rutas de comerciante y check-in desde la reserva". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-02): compuertas locales (1020 pruebas JVM) y prueba en el Samsung (`docs/pruebas-telefono.md` #54); falta la firma de Osmar.
