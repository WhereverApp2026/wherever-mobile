# NV-101 — «Recibir reservaciones» que sí cambia y cupón que se canjea en el mostrador

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en teléfono del ciclo de cupones (Samsung SM-A346M, 2026-12-04). Frames: 58_NegPerfil, 47_DetCupon, 55_Reservar y 26_DetReserva. Rama `fix/nv-101-reservas-switch-cupon`. **Implementada (2026-12-04); falta la prueba en teléfono.**

## 1. Objetivo

Que el negocio pueda prender y apagar «Recibir reservaciones», y que el cliente que reserva desde un cupón sepa que el cupón se canjea con su código al llegar.

## 2. Alcance / No-alcance

### Lo que se vio

- En 58_NegPerfil el switch «Recibir reservaciones» no se podía cambiar: `PUT /negocios/{id}/reservas-config` guardaba (200), pero responde solo `{reservas_config, version}` y la app esperaba el perfil completo. Salía «El servidor respondió algo inesperado», el switch se quedaba en su lugar con la versión vieja y el siguiente toque daba 409 («El negocio cambió»).
- «Reservar con este cupón» (47_DetCupon) abre la reservación normal: `POST /reservas` no tiene campo de cupón y el negocio no ve cupones en sus reservaciones. El cliente esperaba un aviso de que la reservación iba con cupón.
- Cuando el negocio registra la llegada con el código, el detalle de la reserva del cliente solo cambiaba a una etiqueta pequeña «Asististe», y únicamente al volver a abrirlo: no se veía que el código quedó registrado. La API no avisa al cliente por push.

### Historias y criterios de aceptación

- [x] Tocar «Recibir reservaciones» guarda y el switch queda en el valor nuevo con la versión que devolvió la API: un segundo toque no da 409 (D-101a).
- [x] Desde 47_DetCupon, 55_Reservar muestra «Vas con tu cupón «…». La reservación no lo registra: al llegar, muestra su código en el mostrador y ahí se canjea.» Desde la ficha del lugar no sale (D-101b).
- [x] En 26_DetReserva, con la llegada registrada sale «Llegada registrada: el negocio confirmó tu código. ¡Disfruta tu visita!» y ya no la política de cancelación. El detalle se vuelve a pedir al volver a la pantalla y, el día de una reserva confirmada, cada 15 s mientras está abierto (D-101c).
- [x] Los enlaces a Explorar desde otras pantallas (Cupones «Explorar lugares», categorías de Inicio, «Ver todos» del Sello y la búsqueda) cambian a la pestaña Explorar. Antes la apilaban: en el A31 (2026-12-07), Perfil → Cupones → «Explorar lugares» → Inicio → Perfil abría Explorar y Perfil ya no respondía (D-101d).
- [x] La pestaña Perfil abre siempre Perfil, no la última pantalla que se vio dentro de ella (pedido de Borre, 2026-12-07; D-101e).

### Decisiones

- **D-101a — la respuesta corta de `reservas-config`.** El repositorio de 58 lee `{reservas_config, version}` (el mismo `SavedConfigDto` de «Horas y cupo») y actualiza solo `acepta_reservas` y `version` del perfil que ya tenía.
- **D-101b — el cupón no va en la reservación (decisión de Borre, 2026-12-04).** El cupón se registra solo con su código al llegar al negocio (50_NegCheckin, nv-72). La app no le pide a la API ligar cupón y reservación; solo lo dice en 55 para que nadie espere verlo en la reservación.
- **D-101c — el detalle se refresca solo el día de la reserva.** Sin push del backend, la app pide `GET /reservas/{id}` cada 15 s solo con la pantalla visible, la reserva confirmada y del día; para al registrarse la llegada o al salir. Al volver a la pantalla se pide una vez.
- **D-101d — Explorar es pestaña, no pantalla apilada.** Las pestañas guardan su pila al cambiar (`saveState`/`restoreState`); con Explorar apilada dentro de Perfil, restaurar Perfil mostraba Explorar. Sin filtros se usa `openTab(EXPLORE)`; con filtros, `openExplore`, que cambia de pestaña sin restaurar la anterior para aplicar el filtro.
- **D-101e — Perfil vuelve a su raíz.** `openTab(PROFILE)` no restaura la pila guardada de Perfil (`restoreState = false`); Inicio, Explorar y Planes la siguen restaurando.

### No-alcance

- Ligar el cupón a la reservación o mostrarlo en las reservaciones del negocio (D-101b).
- Recordatorio del cupón en la confirmación de la reservación: la API no guarda el cupón y la app tampoco.

### Depende de

nv-38 (58_NegPerfil), nv-29 (47_DetCupon) y nv-54 (55_Reservar), en `main`.

## 3. Contratos (API y navegación)

- `PUT /api/v1/negocios/{id}/reservas-config` con `If-Match` → `{reservas_config, version}` (ya documentado en `docs/routes.md`; la app lo leía mal en 58).
- `ReserveRoute(placeId, placeName, couponTitle)`: `couponTitle` opcional, vacío por omisión. Registrada en `docs/routes.md`.

## 4. Modelo de datos

Sin Room. `ReserveUiState.couponTitle`.

## 5. Seguridad y privacidad

Sin datos nuevos: el título del cupón ya estaba en la cartera y solo viaja en la ruta de navegación.

## 6. Tests / Gates

- Data: `BusinessProfileRepositoryImplTest`: `reservas-config` con la respuesta corta conserva nombre y cuenta y toma la versión nueva.
- Unit: `ReservationsViewModelsTest`: con `couponTitle` desde 47 y sin él; el detalle se vuelve a pedir el día de la reserva hasta la llegada, y otro día solo al volver a la pantalla.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA apaga y prende «Recibir reservaciones» dos veces seguidas sin error; QA B reserva desde 47_DetCupon y ve el aviso; Café Prueba QA registra la llegada y QA B la ve en 26 sin salir de la pantalla. Perfil → Cupones → «Explorar lugares» → Inicio → Perfil abre Perfil.

## 7. Plan de entrega

Un PR: "fix(nv-101): «Recibir reservaciones» que sí cambia, aviso del cupón al reservar y llegada registrada". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-07): compuertas locales verdes con `main` mezclado (1287 pruebas JVM; detekt con JDK 17). En el A31 se probó la llegada registrada y las pestañas; falta en teléfono el aviso del cupón en 55 y el switch de 58 con la cuenta de negocio, y la firma.
