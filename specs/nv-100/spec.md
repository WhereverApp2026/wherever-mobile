# NV-100 — Alta del negocio: renovar la sesión cuando el backend agrega el rol de comerciante

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en teléfono del alta (2026-12-04, Xiaomi 22101320G, cuenta nueva, `main` en `9fdf90f`). **Origen: Figma (Boceto 2).** Frames: 43_NegRegistro y 44_NegUbic. Rama `feat/nv-100-renovar-token-comerciante`. **Implementada (2026-12-04) y probada en teléfono (#79, 2026-12-07).**

## 1. Objetivo

Que una cuenta que da de alta su primer negocio pase de 43_NegRegistro a 44_NegUbic y guarde la ubicación sin el error «Sin permiso para este recurso».

## 2. Alcance / No-alcance

### Lo que se vio

- Con una cuenta nueva, `POST /negocios` responde 201 y el backend agrega el rol `comerciante` con `requiere_refresh: true`. Su contrato dice: «la app refresca antes del paso 2».
- La app guarda `requiere_refresh` en `BusinessDraft.requiresRefresh`, pero nada lo usa. El token sigue diciendo solo `consumidor` y `PATCH /negocios/{id}/alta/2` responde **403** («Sin permiso para este recurso»), aunque se reintente.
- El token solo se renueva ante un 401 (`TokenRefreshAuthenticator`), no ante un 403. En la prueba, el alta siguió hasta que el token caducó solo (unos 20 min): `POST /auth/refresh` → 200 y el mismo `alta/2` → 200 en el mismo segundo.
- Es el Issue #78 (abierto desde el 2026-11-25, asignado a Jorge). El 2026-12-02 dio otro síntoma: al volver a abrir el alta, `GET /negocios/mios` no se pide sin el rol en el token (nv-71), la app no ve el borrador y crea otro (2 borradores de Borre en staging).

### Historias y criterios de aceptación

- [x] Si `POST /negocios` responde `requiere_refresh: true`, la app renueva la sesión (`POST /auth/refresh`) antes de abrir 44_NegUbic. El token nuevo trae `comerciante` y `alta/2` responde 200.
- [x] Sin `requiere_refresh` (una cuenta que ya era comerciante), no se renueva nada.
- [x] Si la renovación falla (sin red, 429 o 503), el negocio creado se conserva, 43 muestra «No pudimos activar tu cuenta de negocio. Revisa tu conexión y toca Continuar otra vez» y «Continuar» vuelve a intentar solo la renovación, sin crear otro negocio.
- [x] Si el refresh es rechazado (401 o 422), la sesión se cierra como hoy y la app manda al inicio de sesión.
- [x] La renovación usa el mismo candado que el `Authenticator`: nunca hay dos `POST /auth/refresh` a la vez con el mismo refresh, porque reusar uno rotado revoca todas las sesiones (D-100a).

### Decisiones

- **D-100a — una sola renovación compartida.** `SessionRefresher` (`core/network`) guarda el candado y la lógica que hoy tiene `TokenRefreshAuthenticator`. El `Authenticator` lo usa ante un 401 y el alta lo pide con `SessionRenewer.renew()`. Porqué: dos candados distintos podrían mandar dos refresh con el mismo token y la API revocaría la familia de sesiones (specs/nv-04 §3.2).
- **D-100b — renovar al crear, no al recibir un 403.** Se sigue el contrato del backend: renovar después de `requiere_refresh`. No se reintenta cualquier 403, porque un 403 normal (otro dueño, cuenta bloqueada) no se arregla renovando.

### No-alcance

- Renovar la sesión ante cualquier 403.
- Otros cambios de rol fuera del alta.

### Estados

43: creando, activando la cuenta de negocio, error al activar con reintento. 44: sin cambios.

### Depende de

nv-34, nv-71 y nv-99 (en `main`).

## 3. Contratos (API y navegación)

- `POST /api/v1/negocios` → 201 con `requiere_refresh?` (sin cambios).
- `POST /api/v1/auth/refresh` con `{refresh_token}` → tokens nuevos; rota el refresh (sin cambios). Ver `docs/routes.md`.

Sin rutas de navegación nuevas.

## 4. Modelo de datos

Sin Room. `SessionRefresher` y `SessionRenewer` en `core/network`; `BusinessOnboardingRepository.activateMerchant()` en el dominio.

## 5. Seguridad y privacidad

- Los tokens siguen cifrados en `TokenStore`; solo cambia **cuándo** se renuevan.
- El candado compartido evita revocar las sesiones por reusar un refresh rotado (D-100a).

## 6. Tests / Gates

- Unit: `TokenRefreshAuthenticatorTest` sin cambios de comportamiento; `SessionRefresherTest` (renueva aunque el token siga vigente, guarda el refresh rotado, sin red = `Network`, 401 cierra la sesión, 503 conserva la sesión).
- Unit: `BusinessOnboardingViewModelTest`: con `requiere_refresh` renueva y abre 44; sin él no renueva; si falla se queda en 43 con el error y «Continuar» reintenta solo la renovación.
- Data: `BusinessOnboardingRepositoryImplTest`: `activateMerchant` delega en `SessionRenewer`.
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes.
- Teléfono: alta con una cuenta nueva contra staging: 43 → 44 → «Continuar» guarda la ubicación sin 403.

## 7. Plan de entrega

Un PR: "fix(nv-100): alta del negocio: renovar la sesión cuando el backend agrega el rol de comerciante". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-07): compuertas locales verdes con `main` mezclado (1292 pruebas JVM; detekt con JDK 17) y probada en el Samsung SM-A315G con una cuenta nueva como comerciante (`docs/pruebas-telefono.md` #79). Falta la firma de Osmar.
