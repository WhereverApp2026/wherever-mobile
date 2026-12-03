# plan.md — NV-96 — Verificar el correo al registrarse y cuenta borrada en los chats

> Deriva de `specs/nv-96/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/auth/ui`: `CheckEmailViewModel` (modo alta, correo del perfil, refresco al verificar), `CheckEmailScreen` («Hacerlo después», `BackHandler`), `RegisterScreen` (`onRegistered(email)`).
- `feature/profile/ui`: «Verificar correo» en `EditProfileScreen`.
- `feature/reservations/ui`: `needsEmailVerification` y enlace en `ReserveScreen`.
- `feature/groups/data`: `GroupMessageDao.replaceSent`; `GroupsRepositoryImpl.refreshMessages`.
- `feature/directchat/ui`: `otherDeleted`, `readOnly`, `isMine` y cabecera genérica.
- `navigation`: `CheckEmailRoute(email, onboarding)`; `checkEmail()` fuera de `WhereverNavHost`.
- `docs/routes.md`, `docs/pruebas-telefono.md`, `Memoria.md`.

## 2. Guardarraíles
- Textos en `strings.xml`; sin migración de Room.

## 3. Pruebas
- Las de la sección 6 de la spec (regresión; sin pruebas nuevas por pedido de Osmar).

## 4. Secuencia
1. Verificar correo (registro, Datos personales, Reservar).
2. Cuenta borrada (grupo y ChatAmigo).
3. Compuertas, documentos y PR.

## 5. Verificación
- `./gradlew assembleDebug ktlintCheck detekt lintDebug testDebugUnitTest koverVerifyDebug`, `scripts/check_specs.sh`, `scripts/check_sdd.sh`, `scripts/critic-guardrails.sh`.
