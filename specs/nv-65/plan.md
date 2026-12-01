# plan.md — NV-65 — Mi ubicación en el mapa

> Deriva de `specs/nv-65/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/places/ui/ExploreMapViewModel.kt`: `here`, `recenter` y `recenter()`.
- `feature/places/ui/ExploreMapScreen.kt`: marcador de mi ubicación (`rememberMeIcon`), `LaunchedEffect(recenter)` y el botón.
- `res/drawable/ic_wh_navigation.xml` y `strings.xml` (`map_recenter`).

## 2. Guardarraíles
- Colores y medidas del sistema de diseño; sin hex en Kotlin.
- La ubicación no sale del estado de la pantalla.

## 3. Pruebas
- `ExploreMapViewModelTest` y teléfono.

## 4. Secuencia
1. Spec.
2. ViewModel.
3. Mapa y botón.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
