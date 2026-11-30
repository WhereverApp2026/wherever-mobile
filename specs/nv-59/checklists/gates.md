# Checklist — NV-59 — Estados reales del negocio

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (Borre, 2026-11-29).

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt: CI)
- [x] Unitarias, Data, Security y Arquitectura verdes (877 pruebas)
- [x] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos, sin tokens en logs, solo HTTPS
- [x] Probado en teléfono contra staging
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
