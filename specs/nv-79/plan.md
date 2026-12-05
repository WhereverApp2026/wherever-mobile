# plan.md — NV-79 — Cupones del cliente: guardar, quitar y cupones cerca

> Deriva de `specs/nv-79/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/coupons`: API, DTO, repositorio, ViewModel y pantalla (guardar en «Cerca de ti», D-79a; quitar con deshacer, D-79b).
- `core/location`: la ubicación del momento solo con permiso ya dado (D-79c).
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
- `./gradlew assembleDebug`, `ktlintCheck`, `detekt` (JDK 17), `lintDebug`, `testDebugUnitTest`, `koverVerify`.
