# NV-92 — Cuenta borrada al momento y autores anónimos

> Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec escrita (falta la firma del revisor)
- [x] 2. Borrado con 204 y 409 `reservas_futuras`; sin «Cancelar eliminación»
- [x] 3. Autor anónimo en el chat de grupo y en el chat directo
- [x] 4. «Persona no encontrada» en el perfil
- [x] 5. Compuertas locales
- [ ] 6. Prueba en teléfono contra staging con backend nv-104
- [x] 7. `Memoria.md`, `docs/routes.md` y `docs/pendientes.md`

## T2 — Pruebas
- [x] Unit: ViewModels de EliminarCuenta, arranque, ChatAmigo, perfil y chat de grupo.
- [x] Integración: Data con MockWebServer (204, 409, autor y `otro` sin `id`).
- [x] Seguridad: Security: `DeletedAccountSecurityTest`, `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
