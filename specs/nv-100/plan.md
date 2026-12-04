# plan.md — NV-100 — Alta del negocio: renovar la sesión cuando el backend agrega el rol de comerciante

> Deriva de `specs/nv-100/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `core/network`: `SessionRefresher` (candado y renovación, D-100a), `SessionRenewer` y `TokenSessionRenewer`; `TokenRefreshAuthenticator` delega en `SessionRefresher`.
- `core/di/NetworkModule`: un solo `SessionRefresher` para el `Authenticator` y el alta.
- `feature/business`: `BusinessOnboardingRepository.activateMerchant()` y ViewModel (renovar tras `requiere_refresh`, reintento).
- `res/values/strings.xml`: el error al activar.

## 2. Guardarraíles
- Cadena de red sin cambios (constitución §4); el `Authenticator` sigue renovando una vez ante un 401.
- Dispatchers inyectados; sin tokens en logs.

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Spec.
2. `SessionRefresher` y pruebas.
3. Repositorio y ViewModel; pruebas.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `detekt` (JDK 17), `lintDebug`, `testDebugUnitTest`, `koverVerify`.
