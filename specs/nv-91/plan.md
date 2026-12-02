# plan.md — NV-91 — Administración de la plataforma (decidir dónde vive)

> Deriva de `specs/nv-91/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/admin (nuevo, si se elige la app)`: API, DTO, repositorio, ViewModel y pantalla.
- `res/values/strings.xml`: textos nuevos (sin textos fijos en Kotlin).
- `docs/routes.md`: rutas copiadas del backend.

## 2. Guardarraíles
- Colores y medidas del sistema de diseño; sin hex en Kotlin.
- Sin secretos ni datos personales en logs.

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Confirmar la spec con el revisor.
2. Contrato y repositorio.
3. ViewModel y pantalla.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
