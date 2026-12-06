# NV-75 — Invitar a un plan, abrir un plan compartido y unirse por enlace

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: InvitarPlan, 42_Compartir y 45_GrupoChat. Rama `feat/nv-75-invitar-compartir`. **Implementada el 2026-12-04 y probada en el teléfono el 2026-12-05 (Diego, `docs/pruebas-telefono.md` #72; falta InvitarPlan desde ChatAmigo).**

## 1. Objetivo

Cerrar el ciclo de compartir: hoy se genera el enlace, pero no se puede revocar, abrir dentro de la app ni usar para entrar al grupo.

## 2. Alcance / No-alcance

### Lo que se vio

La app crea el enlace (`POST /planes/{id}/compartir`) y comparte por chat, pero no usa `POST /planes/{id}/invitaciones`, `DELETE .../compartir`, `POST /planes/compartidos` ni `POST /grupos/unirse`.

### Historias y criterios de aceptación

- [x] InvitarPlan elige amigos y manda `POST /planes/{id}/invitaciones` con `{usuarios}`. Antes buscaba el grupo del plan en `GET /grupos` y llamaba a `POST /grupos` o `POST /grupos/{id}/integrantes`; ahora es una sola llamada (`GroupMembersRepositoryImpl.inviteToPlan`).
- [x] 42_Compartir muestra «Dejar de compartir» con enlace activo (`DELETE /planes/{id}/compartir`), con confirmación; un 404 (ya no había enlace) cuenta como hecho (D-75a).
- [x] Abrir un enlace de Wherever (`wherever://plan/{codigo}` o el enlace web) muestra la vista pública con `POST /planes/compartidos` y ofrece «Unirme» (`POST /grupos/unirse` con `{codigo}`), que abre 45_GrupoChat (D-75b, D-75c).
- [x] El código nunca va en la URL de la API ni en logs (`SharedPlanSecurityTest`).

### Decisiones tomadas

- **D-75a — un enlace por visita a 39_Plan.** La API no dice si el plan ya tiene enlace y crear otro revoca el anterior. El icono Compartir abre 42_Compartir y crea el enlace solo la primera vez; mientras la pantalla siga abierta, reabrir la hoja reusa el mismo. «Dejar de compartir» lo olvida, y el siguiente toque crea uno nuevo. Un 404 al revocar (ya no había enlace) se trata como hecho.
- **D-75b — qué enlaces abre la app.** El backend arma `{APP_LINK_BASE}/plan#codigo=…`; en staging `APP_LINK_BASE` es el host de la API y esa ruta no tiene página web (404). La app registra ese host con ruta exacta `/plan` (sacado de `API_BASE_URL` en `build.gradle.kts`) y `wherever://plan`, con `android:autoVerify="false"` (Android Lint exige decirlo). Sin verificación, Android 12 o más nuevo abre el enlace web en el navegador salvo que se active «Abrir enlaces compatibles» para Wherever; los App Links verificados (`assetlinks.json` en el dominio) siguen fuera de alcance y se piden al backend cuando haya dominio propio. `sharedPlanCode` valida esquema, host, ruta y el código (base64url de 16 a 64) antes de abrir nada.
- **D-75c — solo con sesión.** Como los push, el enlace solo navega con sesión y con la cuenta sin borrado pendiente: «Unirme» necesita cuenta. Sin sesión, la app abre donde le toca y el enlace se ignora.
- **D-75d — «ya soy integrante» no tiene pantalla propia.** `POST /grupos/unirse` devuelve el grupo aunque ya fuera integrante (y al organizador, el suyo), así que «Unirme» abre el chat en los dos casos. Lleno: la vista lo dice si `cupo.ocupados ≥ cupo.max` o si unirse da 409. Vencido o revocado: la API no los distingue al abrir (404) y la pantalla dice «Este enlace ya no sirve»; 410 al unirse da lo mismo.
- Sin Figma en la sesión: 42_Compartir y la vista pública usan los componentes del sistema de diseño (`WhereverBottomSheet`, `SurfaceCard`, `Timeline` de 39_Plan) y se revisan con Jorge.

### No-alcance

- Enlaces de app verificados (App Links) con dominio propio.
- Compartir a historias de Instagram.

### Estados

Vista pública, enlace vencido o revocado, ya soy integrante, cupo lleno y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `POST /api/v1/planes/{id}/invitaciones`.
- `DELETE /api/v1/planes/{id}/compartir`.
- `POST /api/v1/planes/compartidos` con `{codigo}`.
- `POST /api/v1/grupos/unirse` con `{codigo}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`SharedPlanDto` en `feature/plans/data/SharedPlansApi.kt`; dominio `SharedPlan`, `SharedStop`, `SharedPlansRepository` y `sharedPlanCode` en `feature/plans/domain/SharedPlan.kt`. Ruta `SharedPlanRoute(code)`. Sin Room.

## 5. Seguridad y privacidad

El código va en el cuerpo, nunca en la ruta (regla del backend nv-38). Se valida el esquema del enlace antes de abrir nada.

## 6. Tests / Gates

- Unit: lectura del enlace (válido, ajeno, vacío) y ViewModel de la vista pública: `feature/plans/domain/SharedPlanCodeTest`, `feature/plans/ui/SharedPlanViewModelTest` y 42_Compartir en `feature/plans/ui/PlansViewModelsTest`.
- Data: repositorio con MockWebServer para las 4 rutas: `integration/SharedPlansIntegrationTest` (compartidos, unirse, `DELETE compartir`) y `integration/GroupsIntegrationTest` (invitaciones).
- Security: `ArchitectureTest`, `SourceSecurityTest`, `PlatformSecurityTest` (sigue siendo la única actividad exportada) y `security/SharedPlanSecurityTest` (el código no aparece en logs ni en la ruta; filtro https solo en `/plan`, `autoVerify` en `false`).
- Capturas: `42_compartir`, `plan_compartido` y `plan_compartido_vencido` (claro, oscuro, chica con letra grande).
- Contrato probado contra staging el 2026-12-04 con el plan desechable de QA B: compartir 201, vista pública sin sesión 200, código malo 404, QA C se une (200, confirmado) y repetir da 200, el organizador recibe su grupo, revocar 204 y otra vez 404, vista y unirse con el código revocado 404, invitaciones con lista vacía 422.
- Teléfono (2026-12-05, Samsung SM-A346M): QA B comparte, QA C abre el enlace y se une, y el enlace revocado ya no sirve (`docs/pruebas-telefono.md` #72). Falta InvitarPlan desde ChatAmigo.

## 7. Plan de entrega

Un PR: "feat(nv-75): invitar a un plan, abrir un plan compartido y unirse por enlace". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [x] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Diego, 2026-12-04): implementada, probada contra staging y en el teléfono (salvo InvitarPlan desde ChatAmigo); falta la firma de Osmar.
