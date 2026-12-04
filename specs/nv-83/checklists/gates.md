# Checklist — NV-83 — Recuerdo del plan y editar o borrar momentos y postales

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (2026-12-04): falta el teléfono y D-83a.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt también, en local)
- [x] Unitarias, Data, Security y Arquitectura verdes (1154 pruebas JVM: 1153 verdes y `ConnectionIntegrationTest`, que pasa sola: problema de orden local ya conocido; cobertura en la CI del PR)
- [ ] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos ni datos personales en logs
- [ ] Probado en teléfono (contrato contra staging hecho; pantalla pendiente: `docs/pruebas-telefono.md` #66)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
