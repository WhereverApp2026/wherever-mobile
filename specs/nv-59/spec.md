# NV-59 — Estados reales del negocio (aprobado y pausado)

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-29 con la cuenta Prueba QA. Rama `fix/nv-59-estados-negocio`. Toca `nv-34` (alta) y `nv-35` (48_NegPanel).

## 1. Objetivo

Que la app entienda los estados del negocio que de verdad manda la API, para que un negocio aprobado abra el Panel y no regrese al alta.

## 2. Alcance / No-alcance

### Lo que se vio

A las 21:40, con «Cafe Prueba QA» en revisión, el Panel abría bien. A las 22:30 la app mandó a la misma cuenta al paso 5 del alta, y «Enviar solicitud» respondía **409** en `PATCH /negocios/{id}/alta/4` tres veces seguidas, cada una seguida de `GET /negocios/mios` (log `WhereverNet`, solo método, ruta y código).

### Causa

El backend (`internal/negocios/model.go`) usa `borrador`, `en_revision`, `aprobado`, `rechazado` y `pausado`. La app (`BusinessState`) conocía `borrador`, `en_revision`, `rechazado` y `publicado`, que el backend no usa, y **todo estado desconocido lo tomaba como `borrador`**. Con el negocio ya aprobado:
1. `BusinessHomeViewModel` solo dejaba entrar al Panel a negocios `en_revision` o `publicado`; sin ninguno, mandaba al alta.
2. `BusinessOnboardingViewModel` tomaba el negocio aprobado como un borrador abierto y lo retomaba en el paso 5.
3. La API solo deja guardar pasos en `borrador` o `rechazado` (`editables` en `internal/negocios/alta/service.go`) y responde 409 `alta_cerrada`; la app recargaba y volvía al mismo lugar.

Las pruebas no lo vieron porque usaban `publicado`, un estado que la API nunca manda.

### Historias y criterios de aceptación

- [x] `BusinessState` tiene los cinco estados de la API: `DRAFT` (`borrador`), `IN_REVIEW` (`en_revision`), `REJECTED` (`rechazado`), `APPROVED` (`aprobado`) y `PAUSED` (`pausado`). Se quita `PUBLISHED` (`publicado`).
- [x] Un estado que la app no conoce es `UNKNOWN` y **nunca** se trata como borrador: no se retoma en el alta (daría 409) y sí entra al Panel.
- [x] `BusinessState.editable` dice si el alta se puede editar, igual que `editables` del backend: solo `DRAFT` y `REJECTED`.
- [x] 48_NegPanel (`BusinessHomeViewModel`): entran los negocios ya enviados (`!editable`): en revisión, aprobados, pausados y desconocidos. Solo un borrador o un rechazado lleva al alta, como pedía nv-34.
- [x] Alta (`BusinessOnboardingViewModel.load`): retoma el primer negocio en `borrador`, `rechazado` o `en_revision` (este último muestra la pantalla de «en revisión»). Un negocio aprobado o pausado ya no se retoma como borrador.
- [x] 58_NegPerfil (`BusinessProfile.kt`, `BusinessProfileScreen.kt`): se quita `publicado` de los estados que comparan con texto; `aprobado` y `pausado` ya estaban.
- [x] Pruebas con los estados reales de la API: `aprobado` entra al Panel, `pausado` entra al Panel, un estado nuevo entra al Panel y no se retoma en el alta.

### No-alcance

- Mensaje propio para el 409 `alta_cerrada`: con los estados bien leídos la app ya no llega a ese paso con un negocio cerrado; el 409 que quede sigue mostrando `business_conflict` y recargando.
- Mostrar en el Panel que el negocio está pausado o en revisión: lo hace 58_NegPerfil (nv-38).
- Aprobar negocios: es una ruta de administrador del backend (`PATCH /admin/negocios/{id}/revision`); la app no tiene pantalla de administración.

### Estados

Sin estados de pantalla nuevos.

## 3. Contratos (API y navegación)

Sin cambios de contrato: `GET /negocios/mios` ya manda `estado`. Solo cambia cómo se lee. Sin rutas nuevas.

## 4. Modelo de datos

`BusinessState` (dominio): `APPROVED`, `PAUSED` y `UNKNOWN` nuevos, `PUBLISHED` fuera, propiedad `editable`. Sin cambios en Room.

## 5. Seguridad y privacidad

Sin cambios. Sin tokens ni datos personales en logs; solo HTTPS (constitución §6).

## 6. Tests / Gates

- Unit: `BusinessStateTest` (los cinco estados de la API, desconocido y `editable`); `BusinessHomeViewModelTest` (aprobado, pausado y desconocido entran al Panel; solo borrador lleva al alta); `BusinessOnboardingViewModelTest` (un aprobado no se retoma como borrador).
- Data: `BusinessOnboardingRepositoryImplTest` sigue verde; las muestras usan `aprobado` en lugar de `publicado`.
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono contra staging con Prueba QA: con «Cafe Prueba QA» aprobado, entrar a Modo negocio abre 48_NegPanel y no el alta.

## 7. Plan de entrega

Un PR: "fix(nv-59): estados reales del negocio (aprobado y pausado)". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-29): 877 pruebas, ktlint, Android Lint y kover en verde (detekt: CI); en el Samsung, Modo negocio abre 48_NegPanel de «Cafe Prueba QA» con `/panel`, `/estadisticas`, `/reservas` y `/consejo` en 200 y sin `PATCH /alta`. Pendiente de Osmar.
