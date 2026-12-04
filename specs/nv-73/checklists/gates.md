# Checklist — NV-73 — Negocio: cupo por hora, cobros, documentos e insignia del Sello

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (2026-12-04): falta el teléfono.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt también, en local)
- [ ] Unitarias, Data, Security y Arquitectura verdes
- [ ] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos ni datos personales en logs (montos y documentos no se registran)
- [ ] Probado en teléfono (contrato contra staging hecho; pantalla pendiente: `docs/pruebas-telefono.md` #69)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
