# Checklist — NV-79 — Cupones del cliente: guardar, quitar y cupones cerca

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (Borre, 2026-12-04); falta el teléfono y la firma.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint, detekt con JDK 17) sin errores
- [x] Unitarias, Data, Security y Arquitectura verdes (1215; `PlanTripRepositoryTest` falló una vez, intermitente y ajena a nv-79)
- [x] Cobertura ≥45% (`koverVerify`: 82,62 % de líneas)
- [x] Sin secretos ni datos personales en logs (la posición no se registra)
- [ ] Probado en teléfono
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
