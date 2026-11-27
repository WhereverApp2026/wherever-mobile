# plan.md — NV-58 — Verificación de correo con código

> Deriva de `specs/nv-58/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/auth/data/AuthApi.kt` y DTO: `EmailCodeRequestDto(codigo)` en `verifyEmail`.
- `feature/auth/data/AuthRepositoryImpl.kt` y `domain/AuthRepository.kt`: `verifyEmail(code)`.
- `feature/auth/ui/CheckEmailViewModel.kt` y `CheckEmailScreen`: campo de código, Verificar, estados 400/423/429 en modo `VERIFICATION`.
- `feature/auth/domain/EmailLink.kt` y `PendingEmailLink.kt`: sin `VerifyEmail`.
- `feature/auth/ui/VerifyEmailScreen.kt`: se borra.
- `navigation/Routes.kt`, `navigation/WhereverNavHost.kt` y `docs/routes.md`: sin `VerifyEmailRoute`.
- `strings.xml`: textos del código (`check_email_code_*`).

## 2. Guardarraíles
- Validación de formato en el ViewModel, no en el Composable.
- El código no va a `SavedStateHandle`, rutas ni logs.
- Textos en `strings.xml`; sin `dp` ni colores fuera de `core/designsystem`.
- `WhereverNavHost.kt` solo pierde la entrada de `VerifyEmailRoute`; sin cambios de infraestructura de navegación.

## 3. Pruebas
- Unit: `CheckEmailViewModelTest`, `EmailLinkTest`.
- Data: `AuthRepositoryImplTest` (MockWebServer), `EmailLinksIntegrationTest`.
- Security: logs redactados sin el código; `SourceSecurityTest`, `ArchitectureTest`.
- UI: Roborazzi `04_revisa_correo_codigo`.

## 4. Secuencia
1. Spec (este borrador) y revisión de Osmar.
2. Datos y dominio.
3. ViewModel y pantalla.
4. Quitar la verificación por enlace.
5. Pruebas, capturas, compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI); `check_routes.sh`, `check_strings.sh`, `check_specs.sh`.
