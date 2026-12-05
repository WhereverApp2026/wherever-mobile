# NV-101 — «Recibir reservaciones» que sí cambia y cupón que se canjea en el mostrador

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en teléfono del ciclo de cupones (Samsung SM-A346M, 2026-12-04). Frames: 58_NegPerfil, 47_DetCupon y 55_Reservar. Rama `fix/nv-101-reservas-switch-cupon`. **Implementada (2026-12-04); falta la prueba en teléfono.**

## 1. Objetivo

Que el negocio pueda prender y apagar «Recibir reservaciones», y que el cliente que reserva desde un cupón sepa que el cupón se canjea con su código al llegar.

## 2. Alcance / No-alcance

### Lo que se vio

- En 58_NegPerfil el switch «Recibir reservaciones» no se podía cambiar: `PUT /negocios/{id}/reservas-config` guardaba (200), pero responde solo `{reservas_config, version}` y la app esperaba el perfil completo. Salía «El servidor respondió algo inesperado», el switch se quedaba en su lugar con la versión vieja y el siguiente toque daba 409 («El negocio cambió»).
- «Reservar con este cupón» (47_DetCupon) abre la reservación normal: `POST /reservas` no tiene campo de cupón y el negocio no ve cupones en sus reservaciones. El cliente esperaba un aviso de que la reservación iba con cupón.

### Historias y criterios de aceptación

- [x] Tocar «Recibir reservaciones» guarda y el switch queda en el valor nuevo con la versión que devolvió la API: un segundo toque no da 409 (D-101a).
- [x] Desde 47_DetCupon, 55_Reservar muestra «Vas con tu cupón «…». La reservación no lo registra: al llegar, muestra su código en el mostrador y ahí se canjea.» Desde la ficha del lugar no sale (D-101b).

### Decisiones

- **D-101a — la respuesta corta de `reservas-config`.** El repositorio de 58 lee `{reservas_config, version}` (el mismo `SavedConfigDto` de «Horas y cupo») y actualiza solo `acepta_reservas` y `version` del perfil que ya tenía.
- **D-101b — el cupón no va en la reservación (decisión de Borre, 2026-12-04).** El cupón se registra solo con su código al llegar al negocio (50_NegCheckin, nv-72). La app no le pide a la API ligar cupón y reservación; solo lo dice en 55 para que nadie espere verlo en la reservación.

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
- Unit: `ReservationsViewModelsTest`: con `couponTitle` desde 47 y sin él.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA apaga y prende «Recibir reservaciones» dos veces seguidas sin error; QA B reserva desde 47_DetCupon y ve el aviso.

## 7. Plan de entrega

Un PR: "fix(nv-101): «Recibir reservaciones» que sí cambia y aviso del cupón al reservar". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-04). Falta la prueba en teléfono (§6) y la firma.
