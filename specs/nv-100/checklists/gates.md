# Checklist — NV-100 — Alta del negocio: renovar la sesión cuando el backend agrega el rol de comerciante

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (Borre, 2026-12-07); falta la firma.

- [x] Compilación y lint (ktlint, detekt con JDK 17, Android Lint) sin errores (2026-12-07, con `main` mezclado)
- [x] Unitarias, Data, Security y Arquitectura verdes (1292, 0 fallos; `PlanTripRepositoryTest` falló una vez y pasó sola 3 de 3 y en la repetición)
- [x] Cobertura ≥45% (`koverVerify` verde)
- [x] critic PASS, `check_sdd` SDD-OK, `check_specs` SPECS-OK (97 specs), `check_routes` OK, `check_strings` OK
- [x] Sin secretos ni tokens en logs
- [x] Probado en teléfono (`docs/pruebas-telefono.md` #79, Samsung SM-A315G, 2026-12-07)
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
