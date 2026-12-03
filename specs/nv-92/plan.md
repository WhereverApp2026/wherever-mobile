# plan.md — NV-92 — Cuenta borrada al momento y autores anónimos

> Deriva de `specs/nv-92/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/profile/data`: `UsersApi.deleteMe` sin cuerpo de respuesta y sin `cancelDeletion`; `ProfileRepository.deleteAccount` devuelve `Result<Unit>`.
- `feature/settings/ui`: EliminarCuenta con 204, 409 `reservas_futuras` y textos nuevos; se borran `DeletionPendingScreen` y `DeletionPendingViewModel`.
- `navigation`: sin `DeletionPendingRoute`, `StartDestination.DELETION_PENDING` ni `RootEvent.DELETION_PENDING`; `RootEvent.ACCOUNT_DELETED` lleva a Bienvenida.
- `feature/auth`: sin `PostAuthDestination.DELETION_PENDING`.
- `feature/groups`: autor sin `id`, `ChatMessage.anonymous` y avatar genérico.
- `feature/directchat`: `otro` sin `id`; 404 al enviar cierra el campo.
- `feature/friends/ui`: estado «Persona no encontrada».
- `core/designsystem`: `GenericAvatar`.
- `docs/routes.md`, `docs/pendientes.md`, `Memoria.md`.

## 2. Guardarraíles
- Textos en `strings.xml`; colores del sistema de diseño.
- Sin migración de Room (D-92a).

## 3. Pruebas
- Las de la sección 6 de la spec.

## 4. Secuencia
1. Spec.
2. Borrado de la cuenta (API, repositorio, ViewModel, navegación).
3. Autores anónimos y perfil no encontrado.
4. Pruebas, compuertas y PR.

## 5. Verificación
- `./gradlew assembleDebug ktlintCheck detekt lintDebug testDebugUnitTest koverVerifyDebug`, `scripts/check_specs.sh`, `scripts/check_sdd.sh`, `scripts/critic-guardrails.sh`, `scripts/check_routes.sh`, `scripts/check_strings.sh`.
