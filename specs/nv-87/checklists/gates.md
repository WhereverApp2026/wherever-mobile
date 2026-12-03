# Checklist — NV-87 — Mensajes: lista de conversaciones y opciones de un mensaje

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (2026-12-02): falta el teléfono.

- [ ] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt: CI)
- [x] Unitarias, Data, Security y Arquitectura verdes (1081 pruebas JVM (sin capturas): 1080 verdes y una corregida después; ktlint y detekt sin errores; cobertura, lint e instrumentadas en la CI del PR)
- [ ] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos ni datos personales en logs
- [ ] Probado en teléfono (pendiente: `docs/pruebas-telefono.md` #58)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
