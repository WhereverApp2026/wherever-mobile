# NV-72 — Negocio: canjear cupones en el mostrador, estadísticas y borrar

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 50_NegCheckin (`120:7307`, código) y 53_NegCupones (`120:1679`). Rama `feat/nv-72-negocio-cupones-mostrador`, desde `main`. **Implementada (2026-12-02); falta la prueba en teléfono.**

## 1. Objetivo

Que el negocio canjee el cupón que muestra el cliente, vea cómo le va a cada cupón y pueda borrar uno.

## 2. Alcance / No-alcance

### Lo que se vio

- El cliente ya genera el código de canje en 47_DetCupon («Mostrar código», `POST /mis-cupones/{id}/canjear`), pero el negocio no tiene dónde validarlo.
- El código de canje tiene 6 símbolos (`23456789ABCDEFGHJKLMNPQRSTUVWXYZ`) y vive 5 minutos. El de una reserva también tiene 6 caracteres: por la forma no se distinguen.
- `POST /negocios/{id}/cupones/validar` **canjea en el acto** (marca la cartera y suma el uso): la app no puede llamarlo para «probar» un código.
- Figma: 50_NegCheckin solo dibuja reservas (con una fila «Cupón» dentro de la reserva, que la API no relaciona) y 53_NegCupones no tiene estadísticas ni borrar.

### Historias y criterios de aceptación

- [x] En 50_NegCheckin, si el código buscado no es de una reserva de hoy y tiene 6 caracteres, aparece «Canjear como cupón» (D-72a). Al tocarlo se llama `POST cupones/validar` con `{codigo}` en mayúsculas.
- [x] Verde: se muestra el cupón con «Canjeado» y «Aplica el descuento en la cuenta». `repetido: true` avisa que ya se canjeó hace un momento y no cuenta dos veces.
- [x] Rojo (409 `{valido: false, motivo}`): `no_existe`, `ya_usado`, `otro_negocio`, `vencido`, `fuera_de_horario` y `agotado` tienen texto propio; un motivo nuevo cae en un texto genérico.
- [x] Con un código que no es reserva, «Confirmar llegada» queda desactivado y no sale el aviso de reseña verificada. Cambiar el código limpia el resultado.
- [x] La etiqueta del campo pasa a «Código de reserva o cupón».
- [x] En 53_NegCupones, tocar un cupón abre una hoja (D-72b) con vistas, guardados y canjes de los últimos 30 días (`GET .../cupones/{cid}/estadisticas`) y los días con movimiento.
- [x] «Borrar cupón» pide confirmación y llama `DELETE .../cupones/{cid}` con `If-Match`. Con canjes (409 `con_canjes`) avisa que se puede pausar; con otra versión cierra la hoja y recarga la lista (el siguiente intento lleva la versión nueva).

### Decisiones

- **D-72a — el canje va en 50, cuando el código no es de una reserva.** Decisión del usuario (2026-12-02). Porqué: un solo campo para el mostrador y el canje siempre lo confirma el dueño con un botón, porque `validar` no se puede usar para probar. Primero se busca la reserva (sin efectos) y solo si no hay se ofrece el canje. Se sale de Figma: anotado para Jorge.
- **D-72b — estadísticas y borrar en una hoja del cupón.** Figma no las dibuja. Se usan los mosaicos de 56_NegStats (`StatTile`) y `ConfirmDialog`.

### No-alcance

- Escanear el código con la cámara: el cliente lo muestra como texto (47_DetCupon), no como QR.
- Editar un cupón ya publicado (lo resuelve nv-37) y exportar estadísticas.
- Elegir el rango de fechas de las estadísticas: 30 días fijos (los que da la API por omisión).

### Estados

50: código que no es reserva con «Canjear como cupón», canjeando, verde, verde repetido, rojo por motivo y error de red. 53: hoja cargando, con datos, sin movimiento, error con reintentar, confirmación de borrado y borrando.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

Copiados en `docs/routes.md` («Contratos del canje y las estadísticas de cupones»):

- `POST /api/v1/negocios/{id}/cupones/validar` `{codigo}` → 200 `{valido: true, cupon, repetido?}` o 409 `{valido: false, motivo}` (el 409 no trae el error estándar). Límite 60 cada 10 min.
- `GET /api/v1/negocios/{id}/cupones/{cid}/estadisticas` → `{cupon_id, dias[{dia, vistas, guardados, canjes}], totales}`.
- `DELETE /api/v1/negocios/{id}/cupones/{cid}` con `If-Match` → 204; con canjes 409 `con_canjes`.

Sin rutas de navegación nuevas.

## 4. Modelo de datos

`CouponRedemption` (`Accepted`/`Rejected`), `RedemptionRejection`, `CouponStats` y `CouponDayStats` en `feature/business/domain`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño del negocio (403 a los demás). El código de canje no se guarda ni se registra (prueba de datos con el log redactado).

## 6. Tests / Gates

- Unit: `CheckinViewModelTest` (se ofrece el canje solo sin reserva y con 6 caracteres; verde; rojo con motivo; cambiar el código limpia; cada motivo tiene texto) y `CouponStatsAndDeleteTest` (abrir la hoja con estadísticas, error, borrar con confirmación, `con_canjes`, otra versión, cancelar).
- Data: `BusinessCouponsRepositoryImplTest` (verde, repetido y rojo; 409 sin motivo y 403; estadísticas; `DELETE` con `If-Match`; el código no sale en el log).
- Capturas: `50_neg_checkin_cupon`, `50_neg_checkin_no_reserva` y las de 50 con la etiqueta nueva.
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes.
- Teléfono: Borre genera un código en 47_DetCupon y Café Prueba QA lo canjea en 50; repetir el código; ver la hoja de 53 y borrar un cupón sin canjes.

## 7. Plan de entrega

Un PR: "feat(nv-72): canjear cupones en el mostrador, estadísticas y borrar". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia: compuertas locales verdes (2026-12-02); falta la prueba en teléfono (§6) y la firma de Osmar.
