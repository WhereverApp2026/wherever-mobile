# NV-64 — QR del mostrador

> Hecho el 2026-11-30, pendiente de revisión, en `feat/nv-64-qr-mostrador`. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-64/spec.md` (borrador)
- [x] 2. `GET /negocios/{id}/qr` y `checkinCodeFromQr`
- [x] 3. Pantalla «QR del mostrador» y fila en 58_NegPerfil
- [x] 4. Pruebas y captura
- [x] 5. Compuertas y prueba en teléfono (escaneado; reseña y respuesta con IA)
- [x] 6. `Memoria.md`

## T2 — Pruebas
- [x] Unit: `CounterQrViewModelTest`, `ArrivalViewModelTest`.
- [x] Integración: Data: `BusinessProfileRepositoryImplTest`.
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
