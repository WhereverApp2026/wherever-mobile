# plan.md — NV-93 — Mensajes con amigos a un toque

> Deriva de `specs/nv-93/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/directchat/data`: `GET conversaciones`, `ConversationDto` con `ultimo_mensaje` y `no_leidos`.
- `feature/directchat/domain`: `ConversationSummary` y `DirectChatRepository.conversations()`.
- `feature/directchat/ui`: `MessagesScreen`, `MessagesViewModel` y `UnreadMessagesViewModel`.
- `feature/home/ui/HomeCover.kt`: botón de mensajes junto a la campana.
- `feature/friends/ui/FriendsScreen.kt`: burbuja por amigo.
- `navigation/Routes.kt` y `WhereverNavHost.kt`: `MessagesRoute`.
- `res/values/strings.xml`: textos nuevos.

## 2. Guardarraíles
- Colores y medidas del sistema de diseño; sin hex en Kotlin. Ícono `ic_chat` que ya existe.
- Sin secretos ni datos personales en logs.

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Ruta elegida por Osmar (D-93a).
2. Contrato y repositorio.
3. ViewModels, pantalla y accesos.
4. Compuertas, capturas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug ktlintCheck detekt lintDebug testDebugUnitTest koverVerifyDebug`, `scripts/check_specs.sh`, `scripts/check_sdd.sh`, `scripts/critic-guardrails.sh`.
