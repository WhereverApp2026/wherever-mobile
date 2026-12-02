# Checklist — NV-70 — Entrar con Google

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (2026-12-02), implementada en `feat/nv-70-google`.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores; detekt también en local (JDK 17)
- [x] Unitarias, Data, Security y Arquitectura verdes
- [x] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos ni datos personales en logs (`SourceSecurityTest`)
- [x] Probado en teléfono (`docs/pruebas-telefono.md` #49, Xiaomi 22101320G contra staging)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
