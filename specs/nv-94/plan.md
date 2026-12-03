# plan.md — NV-94 — Iniciar el plan completo

> Deriva de `specs/nv-94/spec.md`. Respeta constitución §4 (cadena de red y capas). Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- Dominio: `feature/plans/domain/PlanTrip.kt` (`PlanTrip` y `DirectionsRepository.trip`, tramos en paralelo).
- UI: `PlanTripViewModel` y `PlanTripScreen` («Tu recorrido»); `PlanNavigateViewModel` y `PlanNavigateScreen` con modo plan (`trip`, `nextStop`, `TRIP_ADVANCE_KEY`); `loadRouteTargets` en `RouteTarget.kt`; `DirectionsMap` dibuja más tramos y pines.
- Navegación: `PlanTripRoute(id)` y `PlanNavigateRoute(..., trip)` en `Routes.kt` y `WhereverNavHost.kt`; «Iniciar plan» en 39_Plan.
- Sin cambios de datos: reusa `DirectionsRepositoryImpl` (`GET /geo/ruta`) de nv-30.

## 2. Guardarraíles
- Constitución §2-§6: sin lógica de negocio en Composables, textos en `strings.xml`, sin secretos.
- Ubicación solo en primer plano; la precisa solo al tocar Empezar; nunca en disco ni en logs.
- No se inventan pasos ni tramos: un tramo fallido es error.

## 3. Pruebas

### Unitarias
- `PlanTripTest`, `PlanTripViewModelsTest`.

### Integración (MockWebServer con el contrato publicado)
- `PlanTripRepositoryTest`: tramos a la vez, orden y 429.

### Seguridad (`docs/masvs-checklist.md`)
- `PlanTripRepositoryTest`: ninguna coordenada en el log.

### Otras
- Capturas de Roborazzi de «Tu recorrido», 18 en modo plan y 39_Plan.

## 4. Secuencia
1. Decisiones D-94a a D-94d con Osmar.
2. Dominio y datos (tramos en paralelo).
3. «Tu recorrido» y modo plan de 18.
4. Pruebas, capturas, compuertas y PR.

## 5. Verificación
- `./gradlew assembleDebug ktlintCheck detekt lintDebug testDebugUnitTest koverVerifyDebug` (JDK 17).
- `scripts/check_specs.sh`, `scripts/check_sdd.sh`, `scripts/critic-guardrails.sh`.
- Teléfono contra staging: `docs/pruebas-telefono.md` #53.
