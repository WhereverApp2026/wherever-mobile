# plan.md — NV-84 — Búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos

> Deriva de `specs/nv-84/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/places/data` y `domain`: `PlacesApi` (`autocomplete`, `count`, `clearRecentlyViewed`), `FavoritesApi.searchFavorites`, DTO y repositorios.
- `feature/search/ui`: sugerencias en `SearchViewModel` y `SearchScreen`.
- `feature/places/ui`: 31_Filtros (`FilterSheetView.kt`, estado en `ExploreViewModel`), «Borrar vistos» en `ExploreScreen` y buscador en `FavoritesViewModel`/`FavoritesScreen`.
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
