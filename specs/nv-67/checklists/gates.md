# Checklist — NV-67 — Check-in con anticipo sin pagar y horas locales en Horas y cupo

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: Borrador con evidencia (Borre, 2026-12-02); falta la firma del revisor.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt: CI)
- [x] Unitarias, Data, Security y Arquitectura verdes
- [x] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Sin secretos, sin tokens en logs, solo HTTPS
- [x] Probado en teléfono contra staging (2026-12-02, #48: pago con Stripe, check-in «Pagado» y «Llegó»; horas de 55)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
