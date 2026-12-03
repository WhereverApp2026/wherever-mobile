# NV-94 — Iniciar el plan completo

> Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-94/spec.md` con decisiones aprobadas por Osmar (2026-12-02)
- [ ] 2. (No aplica, spec §4) Entidad Room + DAO + esquema exportado + migración
- [x] 3. DTO de red + mapeos + `AppError` (reusa `GET /geo/ruta` de nv-30)
- [x] 4. Tramos en paralelo (`DirectionsRepository.trip`) sin Dispatchers fijos
- [x] 5. ViewModels con `UiState` y `StateFlow` (`PlanTripViewModel`, modo plan de `PlanNavigateViewModel`)
- [x] 6. Pantallas Compose sin lógica; textos en `strings.xml`; rutas en `docs/routes.md`
- [x] 7. Pruebas de los tres tipos (T2)
- [x] 8. Gates: cobertura ≥45% + `routes.md` vivo
- [ ] 9. APK + verificación en teléfono contra staging (`docs/pruebas-telefono.md` #52)
- [x] 10. Actualizar `Memoria.md` + `CHECKLIST_PR.md`

## T2 — Pruebas previstas
- [x] Unit: `PlanTripTest`, `PlanTripViewModelsTest`.
- [x] Data: `PlanTripRepositoryTest` (tramos a la vez, orden, 429).
- [x] Security: `PlanTripRepositoryTest` (sin coordenadas en el log).

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
