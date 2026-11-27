# NV-58 — Verificación de correo con código

> Borrador el 2026-11-26 en `feat/nv-58-codigo-verificacion`. Plantilla: `.specify/templates/tasks-template.md`.

## T0 — Antes de codificar
- [ ] Osmar aprueba la spec
- [ ] Jorge revisa D-58a (sin maqueta del campo de código)

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-58/spec.md` (borrador)
- [ ] 2. DTO, `AuthApi` y `AuthRepository.verifyEmail(code)`
- [ ] 3. `CheckEmailViewModel` y pantalla en modo verificación
- [ ] 4. Quitar `EmailLink.VerifyEmail`, `VerifyEmailRoute` y VerificarCorreo; `docs/routes.md`
- [ ] 5. Vistas previas y capturas de Roborazzi
- [ ] 6. Compuertas y prueba en teléfono contra staging
- [ ] 7. `Memoria.md`, `docs/pendientes.md` y `docs/pruebas-telefono.md`
- **No hacer**: cambiar restablecer la contraseña (sigue con enlace, D-1 del backend).

## T2 — Pruebas
- [ ] Unit: `CheckEmailViewModelTest` y `EmailLinkTest`.
- [ ] Integración: Data: `AuthRepositoryImplTest` con MockWebServer y `EmailLinksIntegrationTest`.
- [ ] Seguridad: Security: el código no sale en logs; `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
