# NV-58 — Códigos de 6 dígitos del correo

> Código el 2026-11-29 en `feat/nv-58-codigos-correo`. Plantilla: `.specify/templates/tasks-template.md`.

## T0 — Antes de codificar
- [ ] Osmar aprueba la spec. El 2026-11-29 se pidió implementar antes de esa aprobación, porque sin nv-58 ninguna cuenta nueva puede verificar el correo ni reservar. La spec y el código se revisan juntos en el mismo PR.
- [ ] Jorge revisa D-58a (sin maqueta del campo de código) y D-58c (`MainViewModel`, `MainActivity` y manifiesto)
- [x] Confirmar que staging manda correos: sí, `reenviar-verificacion` llegó al correo el 2026-11-30

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-58/spec.md` (borrador)
- [x] 2. DTO, `AuthApi` y `AuthRepository` (`resetPassword` y `verifyEmail` con código)
- [x] 3. `CodeField` (`feature/auth/ui/EmailCode.kt`), NuevaContrasena y 03_Recuperar
- [x] 4. 04_RevisaCorreo en verificación
- [x] 5. Quitar `EmailLink`, `PendingEmailLink`, VerificarCorreo y el filtro de enlaces del manifiesto; `docs/routes.md`
- [x] 6. Vistas previas y capturas de Roborazzi (`04_revisa_correo`, `04_revisa_correo_codigo_malo`, `nueva_contrasena`, `nueva_contrasena_codigo_bloqueado`, `03_recuperar`)
- [ ] 7. Compuertas y prueba en teléfono contra staging
- [x] 8. `Memoria.md`, `docs/pendientes.md` y `docs/pruebas-telefono.md` (#37 hecha)
- **No hacer**: tocar la descarga de «mis datos» (sigue con enlace).

## T2 — Pruebas
- [x] Unit: `NewPasswordViewModelTest` y la parte de 04_RevisaCorreo de `AuthViewModelsTest`.
- [x] Integración: Data: `EmailCodesIntegrationTest` (MockWebServer: cuerpos exactos, 400 y 423) y `MainViewModelTest` sin enlaces.
- [x] Seguridad: Security: `SourceSecurityTest` también revisa `NewPasswordRoute` y que ninguna ruta lleve `code`/`codigo`; los logs de red solo llevan método, ruta y código HTTP.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
