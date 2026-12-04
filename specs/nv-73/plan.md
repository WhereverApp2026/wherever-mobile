# plan.md — NV-73 — Negocio: cupo por hora, cobros, documentos e insignia del Sello

> Deriva de `specs/nv-73/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/data`: `BusinessOpsApi`, `BusinessOpsRepositoryImpl` y `ReportSaver` con tipo MIME (PDF o SVG).
- `feature/business/domain`: `BusinessOps.kt` y `BusinessOpsRepository`.
- `feature/business/ui`: «Lugares por hora» en `CapacityScreen`/`CapacityViewModel`; `ChargesScreen`/`ChargesViewModel` desde `PaymentsScreen`; `BusinessDocumentsCard` en 58; «Descargar insignia» en `BusinessReviewsScreen`.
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
