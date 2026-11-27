# NV-58 — Códigos de 6 dígitos del correo

> Borrador el 2026-11-27 en `feat/nv-58-codigos-correo`. Plantilla: `.specify/templates/tasks-template.md`.

## T0 — Antes de codificar
- [ ] Osmar aprueba la spec
- [ ] Jorge revisa D-58a (sin maqueta del campo de código) y D-58c (`MainViewModel` y manifiesto)
- [ ] Confirmar que staging manda correos (para la prueba en teléfono)

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-58/spec.md` (borrador)
- [ ] 2. DTO, `AuthApi` y `AuthRepository` (`resetPassword` y `verifyEmail` con código)
- [ ] 3. `CodeField`, NuevaContrasena y 03_Recuperar
- [ ] 4. 04_RevisaCorreo en verificación
- [ ] 5. Quitar `EmailLink`, `PendingEmailLink`, VerificarCorreo y los hosts del manifiesto; `docs/routes.md`
- [ ] 6. Vistas previas y capturas de Roborazzi
- [ ] 7. Compuertas y prueba en teléfono contra staging
- [ ] 8. `Memoria.md`, `docs/pendientes.md` y `docs/pruebas-telefono.md`
- **No hacer**: tocar la descarga de «mis datos» (sigue con enlace).

## T2 — Pruebas
- [ ] Unit: `NewPasswordViewModelTest`, `CheckEmailViewModelTest` y `RecoverViewModelTest`.
- [ ] Integración: Data: `AuthRepositoryImplTest` con MockWebServer, `EmailLinksIntegrationTest` y `MainViewModelTest`.
- [ ] Seguridad: Security: código y contraseña fuera de los logs; `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
