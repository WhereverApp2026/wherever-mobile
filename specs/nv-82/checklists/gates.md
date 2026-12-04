# Checklist — NV-82 — Vaca: mis deudas y editar o borrar gastos

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (2026-12-04): falta el recorrido en teléfono con QA A y B.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt también, en local)
- [x] Unitarias, Data, Security y Arquitectura verdes (1139 pruebas JVM: 1138 verdes y `ConnectionIntegrationTest`, que pasa sola: problema de orden local ya conocido; cobertura en la CI del PR)
- [ ] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos ni datos personales en logs
- [ ] Probado en teléfono (contrato contra staging hecho; recorrido en pantalla pendiente: `docs/pruebas-telefono.md` #65)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
