# plan.md — NV-98 — Alta del negocio: ubicación precisa y municipio correcto

> Deriva de `specs/nv-98/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `core/location`: `LocationProvider.preciseFix()` y `AndroidLocationProvider` (D-98b); `GeoPoint.isPrecise`.
- `feature/business`: `GeocoderAddressLookup` (D-98e), ViewModel (D-98f, estados) y pantalla (permisos juntos, tarjeta con ±m, aviso y «Abrir Ajustes»).
- `res/values/strings.xml`: textos nuevos (sin textos fijos en Kotlin).
- `docs/permissions-matrix.md`: `ACCESS_FINE_LOCATION` también en 44_NegUbic.

## 2. Guardarraíles
- Sin Play Services ni librerías nuevas (constitución §3).
- Colores y medidas del sistema de diseño; sin hex en Kotlin.
- Coordenadas fuera de logs y de la pantalla.
- Dispatchers y relojes inyectados (antigüedad de la posición con el reloj inyectado).

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Confirmar la spec con el revisor (D-98a y D-98d).
2. `core/location`: `preciseFix` y pruebas.
3. Geocoder: municipio y colonia.
4. ViewModel y pantalla; capturas.
5. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `detekt`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug`.
