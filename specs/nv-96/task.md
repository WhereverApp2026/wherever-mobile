# NV-96 — Alta del negocio: número de la dirección, errores con su campo y autollenado

> Implementada el 2026-12-02 (Borre). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. Dominio: separar calle y número, dirección completa
- [x] 3. Datos: paso 2 con `numero`; `GeocoderAddressLookup`
- [x] 4. ViewModel y pantalla: ayuda del campo, errores con campo, autollenado
- [ ] 5. Compuertas (verdes el 2026-12-02) y prueba en teléfono (pendiente)
- [x] 6. `Memoria.md` y `docs/pendientes.md`

## T2 — Pruebas
- [x] Unit: separar número, dirección completa, ViewModel.
- [x] Integración: Data con MockWebServer.
- [x] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
