# NV-58 — Verificación de correo con código de 6 dígitos

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale del cambio del backend nv-91 (`WhereverApp2026/wherever-backend` PR #156, 2026-11-25), ya en staging: `POST /auth/verificar-correo` sin sesión responde 401 `no_autenticado`. Modifica lo hecho en `nv-08` (04_RevisaCorreo y VerificarCorreo).

## 1. Objetivo

Que la persona verifique su correo escribiendo en la app el código de 6 dígitos que le llega, en lugar de abrir un enlace. Desde nv-91 la app ya no puede verificar: manda `{token}` a una ruta que ahora pide `{codigo}` y sesión.

## 2. Alcance / No-alcance

### Historias y criterios de aceptación

- [ ] 04_RevisaCorreo en modo verificación (se abre desde el aviso de Perfil) muestra un campo de 6 dígitos, «Verificar» y «Reenviar código». Ya no ofrece pegar un enlace.
- [ ] El campo acepta solo dígitos y como máximo 6, con teclado numérico (`KeyboardType.NumberPassword`). «Verificar» se habilita con 6 dígitos.
- [ ] Código correcto → aviso «Correo verificado», se refresca el perfil (`GET /usuarios/yo`) y vuelve a Perfil sin el aviso de verificar.
- [ ] Código incorrecto, vencido o ya usado (400) → «El código no es válido o venció. Pide uno nuevo.» bajo el campo; el campo se limpia.
- [ ] 5 intentos fallidos (423) → «Hiciste demasiados intentos. Pide un código nuevo.»; «Verificar» se desactiva hasta reenviar.
- [ ] «Reenviar código» (`POST /auth/reenviar-verificacion`): invalida el anterior, avisa «Te enviamos un código nuevo» y espera 60 s. Con 429 usa `Retry-After` para la cuenta atrás (el tope de 10 al día puede dar horas: se muestra en horas y minutos).
- [ ] Al abrir la pantalla no se manda un código: el registro y el cambio de correo ya lo mandan. El texto dice «Escribe el código que te enviamos a a***@correo.com».
- [ ] Correo ya verificado (200 sin revisar el código) → mismo camino que el correcto.
- [ ] Sin red → aviso de sin conexión, el código escrito se conserva.
- [ ] Modo recuperación sin cambios: sigue con enlace y la opción de pegarlo (D-1 del backend).

### No-alcance

- **Restablecer la contraseña** sigue con enlace (`POST /auth/restablecer {token}`): decisión D-1 de nv-91 del backend, porque la ruta es pública y abre una sesión.
- Ofrecer la verificación justo después del registro: hoy se llega desde el aviso de Perfil (nv-08); cambiarlo es otra historia.
- Pinning y App Links `https` del enlace de restablecer (siguen en `docs/revision-jorge.md`).

### Decisiones

- **D-58a — se reutiliza 04_RevisaCorreo** en lugar de una pantalla nueva. Porqué: ya tiene el modo `VERIFICATION`, el correo enmascarado y la cuenta atrás de reenvío. **Para revisar con Jorge:** no hay maqueta del campo de código en Figma; se arma con los componentes del sistema de diseño.
- **D-58b — se quitan `EmailLink.VerifyEmail`, `VerifyEmailRoute` y la pantalla VerificarCorreo.** Porqué: los enlaces de verificación ya enviados no coinciden con ningún código y vencen solos en el backend; dejar la ruta abriría una pantalla que siempre falla. Un enlace viejo `…/verificar#token=` pegado o abierto se trata como enlace no válido.
- **D-58c — 400 de este endpoint = código no válido.** Porqué: el backend responde 400 genérico (`apperr.BadRequest`) para código malo, vencido, usado o inexistente; `mapApiError` lo da como `AppError.Unknown` con el mensaje de la API. El ViewModel trata cualquier fallo que no sea 423, 429, sin red o 5xx como código no válido, con el texto propio de `strings.xml`.

### Estados

Cargando (verificando o reenviando), error de código, bloqueado (423), esperando reenvío (60 s o `Retry-After`), sin red y verificado.

## 3. Contratos (API y navegación)

Backend `docs/endpoints.md` (nv-04 J1, nv-91):

| Método | Ruta | Cuerpo | Auth | Códigos |
|---|---|---|---|---|
| POST | `/api/v1/auth/verificar-correo` | `{codigo}` (6 dígitos) → `{correo_verificado: true}` | JWT | 200/400/401/403/422/423/429 |
| POST | `/api/v1/auth/reenviar-verificacion` | — (código nuevo, invalida el anterior; 1 cada 60 s, 10 al día) | JWT | 202/401/403/429 |

- 422: el código no tiene 6 dígitos (la app no lo manda así; si llega, mismo texto que 400).
- 401: lo atiende el `Authenticator` (renueva una vez); si falla, sesión cerrada como en el resto de la app.
- 403: cuenta en eliminación o no activa → error genérico.
- Navegación: `CheckEmailRoute(mode, email)` sin cambios. Se quita `VerifyEmailRoute` de `navigation/Routes.kt`, `WhereverNavHost.kt` y `docs/routes.md`.

## 4. Modelo de datos

- DTO: `EmailTokenRequestDto(token)` → `EmailCodeRequestDto(@SerialName("codigo") code)`.
- Dominio: `AuthRepository.verifyEmail(code: String)`; con éxito refresca el perfil como hoy.
- `EmailLink` queda solo con `ResetPassword`; `PendingEmailLink.verifyToken()` se quita.
- Sin Room ni migraciones.

## 5. Seguridad y privacidad

- El código no se guarda en disco, no va en rutas ni en logs (`RedactedLogging` ya redacta cuerpos de `auth/`; se agrega `codigo` a los campos redactados si no lo está).
- `SavedStateHandle` no guarda el código: se pierde al morir el proceso y la persona lo vuelve a escribir.
- Solo HTTPS; la ruta exige sesión, así que no se puede verificar sin haber entrado (constitución §6).

## 6. Tests / Gates

- Unit: `CheckEmailViewModelTest` (modo verificación): solo dígitos y máximo 6, habilitar con 6, éxito, 400 y 422 = código no válido y campo limpio, 423 bloquea hasta reenviar, reenviar con 60 s y con `Retry-After`, sin red conserva el código. `EmailLinkTest`: `…/verificar#token=` ya no se reconoce; `…/restablecer#token=` sigue.
- Data: `AuthRepositoryImplTest` con MockWebServer: `POST /auth/verificar-correo` manda `{"codigo":"123456"}` con `Authorization`, 200 refresca `GET /usuarios/yo`, 400/423/429 a su `AppError`. `EmailLinksIntegrationTest` sin el caso de verificación.
- Security: `SourceSecurityTest` y `ArchitectureTest` verdes; prueba de que el código no aparece en los logs redactados.
- UI: captura de Roborazzi `04_revisa_correo_codigo` (claro, oscuro, letra grande) y el estado de error.
- Prueba en teléfono contra staging con una cuenta sin verificar (registro nuevo o cambio de correo).

## 7. Plan de entrega

Un PR: "feat(nv-58): verificación de correo con código de 6 dígitos". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Borre, 2026-11-26), sin código. Pendiente de Osmar; D-58a para revisar con Jorge.
