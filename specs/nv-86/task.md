# NV-86 — Eventos del negocio: lista, crear y detalle

> Implementada en parte el 2026-12-02; falta la prueba en teléfono (`docs/pruebas-telefono.md` #61). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. Contrato, DTO y repositorio (lo que la API permite; ver spec §3)
- [x] 3. ViewModel y pantalla (lo que la API permite; ver spec §3)
- [ ] 4. Compuertas y prueba en teléfono (pruebas JVM, ktlint y detekt; el resto en la CI; teléfono pendiente)
- [ ] 5. `Memoria.md` y `docs/avance.md` (`Memoria.md` al día; no suma a los 162 frames)

## T2 — Pruebas
- [x] Unit: ViewModel y mapeos.
- [x] Integración: Data con MockWebServer.
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
