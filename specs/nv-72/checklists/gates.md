# Checklist — NV-72 — Negocio: canjear cupones en el mostrador, estadísticas y borrar

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: compuertas locales verdes (2026-12-02); falta el teléfono y la firma.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt: CI, no corre con JDK 25)
- [x] Unitarias, Data, Security y Arquitectura verdes (1009 pruebas, 0 fallos)
- [x] Cobertura ≥45% (`koverVerify`: 82,45 % de líneas)
- [x] Sin secretos ni datos personales en logs (el código de canje no se registra: prueba en `BusinessCouponsRepositoryImplTest`)
- [ ] Probado en teléfono
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
