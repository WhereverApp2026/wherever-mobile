# NV-98 — Alta del negocio: ubicación precisa y municipio correcto

> Spec escrita el 2026-12-02 (Borre), sin código. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [ ] 2. `core/location`: `preciseFix` (GPS, 20 s, posición de menos de 2 min; la red cuenta como aproximada)
- [ ] 2b. Contraste con la dirección escrita (D-98g)
- [ ] 3. `GeocoderAddressLookup`: municipio de `subAdminArea`, colonia de `locality` si falta
- [ ] 4. ViewModel y pantalla: permisos juntos, ±m, aviso con «Abrir Ajustes», «Estoy en mi negocio» reemplaza la dirección (D-98f)
- [ ] 5. `docs/permissions-matrix.md`
- [ ] 6. Compuertas y prueba en teléfono
- [ ] 7. `Memoria.md`

## T2 — Pruebas
- [ ] Unit: `isPrecise`, `addressFromParts`, ViewModel.
- [ ] Data: `AndroidLocationProviderTest` (Robolectric).
- [ ] UI: `OnboardingContentTest` y capturas `44_neg_ubic_*`.
- [ ] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
