# NV-99 — Alta del negocio: publicar al momento y consentimiento que se puede desmarcar

> Implementada el 2026-12-03 en `feat/nv-99-publicar-consentimiento` (Borre). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. `publicar` en la API y el repositorio
- [x] 3. 47_NegListo publicado (D-99a)
- [x] 4. Consentimiento local hasta el primer documento y texto sin «Privacidad» (D-99b, D-99c)
- [x] 5. `docs/routes.md`
- [x] 6. Compuertas (verdes el 2026-12-03, detekt incluido) y prueba en teléfono (#71, 2026-12-04)
- [x] 7. `Memoria.md`

## T2 — Pruebas
- [x] Data: `publicar` con 200 y 422.
- [x] Unit: ViewModel (casilla, primer documento, error al registrar, publicar).
- [x] UI: capturas de 46 y 47 (`46_neg_verif_sin_documentos`, `47_neg_listo_revision` nuevas).
- [x] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
