# Checklist — NV-101 — «Recibir reservaciones» que sí cambia y cupón que se canjea en el mostrador

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (Borre, 2026-12-04); falta la firma.

- [x] Compilación y lint (ktlint, detekt con JDK 17, Android Lint) sin errores (2026-12-07, con `main` mezclado)
- [x] Unitarias, Data, Security y Arquitectura verdes (1287, 0 fallos)
- [x] Cobertura ≥45% (`koverVerify` verde)
- [x] critic PASS, `check_sdd` SDD-OK, `check_specs` SPECS-OK, `check_routes` OK, `check_strings` OK. `check_specs` aún no cuenta specs de tres dígitos; lo arregla nv-100
- [x] Sin secretos ni datos personales en logs
- [ ] Probado en teléfono (`docs/pruebas-telefono.md`): llegada registrada y pestañas en el A31; faltan el aviso del cupón y el switch con la cuenta de negocio
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
