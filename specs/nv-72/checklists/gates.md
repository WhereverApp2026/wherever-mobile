# Checklist — NV-72 — Negocio: canjear cupones en el mostrador, estadísticas y borrar

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: compuertas locales verdes (2026-12-02); falta el teléfono y la firma.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores y detekt (JDK 17) sin errores
- [x] Unitarias, Data, Security y Arquitectura verdes (1009 pruebas, 0 fallos)
- [x] Cobertura ≥45% (`koverVerify`: 82,45 % de líneas)
- [x] Sin secretos ni datos personales en logs (el código de canje no se registra: prueba en `BusinessCouponsRepositoryImplTest`)
- [x] UI instrumentada en teléfono: `CouponsContentTest` y `BusinessHomeContentTest` 6/6 verdes en el Samsung SM-A315G (Android 12), 2026-12-02
- [ ] Probado en teléfono a mano contra staging (spec §6: canje, código repetido, hoja de 53 y borrar)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
