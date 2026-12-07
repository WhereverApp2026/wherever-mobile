# Checklist — NV-79 — Cupones del cliente: guardar, quitar y cupones cerca

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (Borre, 2026-12-04); falta el teléfono y la firma.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint, detekt con JDK 17) sin errores
- [x] Unitarias, Data, Security y Arquitectura verdes (1215 el 2026-12-04; 1299 sin fallos el 2026-12-07 con `main` mezclado)
- [x] Cobertura ≥45% (`koverVerify` verde el 2026-12-04 y el 2026-12-07)
- [x] critic PASS, `check_sdd` SDD-OK, `check_specs` SPECS-OK, `check_routes` OK, `check_strings` OK (2026-12-07)
- [x] Sin secretos ni datos personales en logs (la posición no se registra)
- [x] Probado en teléfono (`docs/pruebas-telefono.md` #80, Samsung SM-A315G, 2026-12-07)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
