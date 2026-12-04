# plan.md — NV-99 — Alta del negocio: publicar al momento y consentimiento que se puede desmarcar

> Deriva de `specs/nv-99/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/data`: `BusinessOnboardingApi.publish` (`POST negocios/{id}/publicar`) en lugar de `enviar-revision`.
- `feature/business/ui`: ViewModel (consentimiento local hasta el primer documento, D-99b) y pantalla (casilla desactivada con nota; 47 publicado, D-99a).
- `core/designsystem`: `LabeledCheckbox` con `enabled`.
- `res/values/strings.xml`: textos de 46 y 47 (sin textos fijos en Kotlin).
- `docs/routes.md`: contrato de `publicar`.

## 2. Guardarraíles
- Colores y medidas del sistema de diseño; sin hex en Kotlin.
- Sin datos personales en logs.

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Spec.
2. Contrato y repositorio.
3. ViewModel y pantalla; capturas.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `detekt` (JDK 17), `lintDebug`, `testDebugUnitTest`, `koverVerify`.
