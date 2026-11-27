# plan.md — NV-58 — Códigos de 6 dígitos del correo

> Deriva de `specs/nv-58/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/auth/data/AuthApi.kt` y DTO: `ResetPasswordRequestDto(correo, codigo, password_nuevo)` y `EmailCodeRequestDto(codigo)`.
- `feature/auth/data/AuthRepositoryImpl.kt` y `domain/AuthRepository.kt`: `resetPassword(email, code, password)` y `verifyEmail(code)`.
- `feature/auth/ui/CodeField.kt` (nuevo): campo de 6 dígitos compartido.
- `feature/auth/ui/RecoverScreen.kt`: textos y navegación a `NewPasswordRoute(email)`.
- `feature/auth/ui/NewPasswordViewModel.kt` y pantalla: código, contraseña, reenviar; 400/422/423/429.
- `feature/auth/ui/CheckEmailViewModel.kt` y pantalla: solo verificación, con código.
- Se borran `feature/auth/domain/EmailLink.kt`, `PendingEmailLink.kt` y `feature/auth/ui/VerifyEmailScreen.kt`.
- `navigation/Routes.kt`, `navigation/WhereverNavHost.kt`, `navigation/MainViewModel.kt`, `AndroidManifest.xml` y `docs/routes.md`: sin enlaces del correo (D-58c, aviso a Jorge).
- `strings.xml`: textos de código (`code_*`), sin los de enlace.

## 2. Guardarraíles
- Validación de formato en los ViewModels, no en los Composables.
- El código no va a `SavedStateHandle`, rutas ni logs.
- Textos en `strings.xml`; sin `dp` ni colores fuera de `core/designsystem`.
- En `navigation/` solo se quitan los casos de enlace; sin cambios de infraestructura.

## 3. Pruebas
- Unit: `NewPasswordViewModelTest`, `CheckEmailViewModelTest`, `RecoverViewModelTest`.
- Data: `AuthRepositoryImplTest` (MockWebServer), `EmailLinksIntegrationTest` y `MainViewModelTest` sin enlaces.
- Security: logs redactados sin código ni contraseña; `SourceSecurityTest`, `ArchitectureTest`.
- UI: Roborazzi de 03_Recuperar, 04_RevisaCorreo y NuevaContrasena.

## 4. Secuencia
1. Spec (este borrador) y revisión de Osmar.
2. Datos y dominio.
3. `CodeField`, NuevaContrasena y Recuperar (restablecer).
4. 04_RevisaCorreo (verificar).
5. Quitar los enlaces del correo.
6. Pruebas, capturas, compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI); `check_routes.sh`, `check_strings.sh`, `check_specs.sh`.
