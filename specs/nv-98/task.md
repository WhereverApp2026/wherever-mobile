# NV-98 — Alta del negocio: ubicación precisa y municipio correcto

> Implementada el 2026-12-03 (Borre). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. `core/location`: `freshFix` (GPS, 20 s, posición de menos de 2 min; la red cuenta como aproximada)
- [x] 2b. Contraste con la dirección escrita (D-98g)
- [x] 3. `GeocoderAddressLookup`: municipio solo de `subAdminArea`, colonia de `locality` si falta (D-98e)
- [x] 4. ViewModel y pantalla: permisos juntos, ±m, aviso con «Abrir ajustes», «Estoy en mi negocio» reemplaza la dirección (D-98f)
- [x] 5. `docs/permissions-matrix.md`
- [x] 6. Compuertas (verdes el 2026-12-03) y prueba en teléfono (#58)
- [x] 7. `Memoria.md`

## T2 — Pruebas
- [x] Unit: `addressFromParts`, `replaceWith`, `metersTo`, ViewModel (precisa, red, aviso de distancia).
- [ ] Data: `AndroidLocationProviderTest` (Robolectric): no se hizo; `freshFix` se probó en el Samsung (GPS ±2 m, red ±100 m).
- [x] UI: capturas `44_neg_ubic_*` y `44_neg_ubic_aproximada_*`.
- [x] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
