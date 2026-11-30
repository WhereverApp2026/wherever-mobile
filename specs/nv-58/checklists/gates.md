# Checklist — NV-58 — Códigos de 6 dígitos del correo

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T0-T3`. Estado: borrador (Borre, 2026-11-27), sin código.

> Orden CI-PR: deps → build → lint → unit → data → security → ui → critic → routes → sdd → coverage → delta-check → mutation → semgrep → deps-scan.

- [x] `./gradlew assembleDebug` y lint (ktlint, Android Lint) sin errores (detekt: CI)
- [x] Unitarias verdes (`plan.md §3`)
- [x] Integración: MockWebServer con el contrato de nv-91 y nv-94, sin staging
- [x] Seguridad verde; el código y la contraseña no aparecen en logs
- [x] `docs/routes.md` con `NewPasswordRoute(email)`, sin `VerifyEmailRoute`, y `check_routes.sh` OK
- [x] Cobertura ≥45% (`scripts/check_coverage.sh --min 45`)
- [ ] Puerta incremental advisory: delta ≥80% (no bloquea)
- [x] Sin secretos, sin tokens en logs, solo HTTPS
- [x] Estados cubiertos: cargando, error de código, bloqueado, esperando reenvío, sin red, listo (restablecer y verificar)
- [ ] Probado en teléfono contra staging: restablecer con una cuenta QA y verificar con una cuenta sin verificar
- [x] `Memoria.md` actualizada, sin secretos
- [ ] Aprobación: Revisor Osmar — fecha:
