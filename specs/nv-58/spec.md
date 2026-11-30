# NV-58 — Códigos de 6 dígitos del correo: verificar el correo y restablecer la contraseña

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de dos cambios del backend (`WhereverApp2026/wherever-backend`), los dos ya en staging:
> - **nv-91** (PR #156, 2026-11-25): verificación de correo con código. `POST /auth/verificar-correo` sin sesión responde 401 `no_autenticado`.
> - **nv-94** (`dbe9187`, 2026-11-27): restablecer la contraseña con código. `POST /auth/restablecer` con `{}` responde 422 y pide `correo`, `codigo` y `password_nuevo`.
>
> Modifica lo hecho en `nv-08`: 03_Recuperar, 04_RevisaCorreo, NuevaContrasena y VerificarCorreo.

## 1. Objetivo

Que la persona escriba en la app el código de 6 dígitos que le llega por correo, para verificar su correo y para restablecer su contraseña, en lugar de abrir un enlace. Desde nv-91 y nv-94 la app no puede hacer ninguna de las dos cosas: manda `{token}` del enlace y el backend ya pide el código.

## 2. Alcance / No-alcance

### Historias y criterios de aceptación

**A. Restablecer la contraseña (nv-94)**

- [ ] 03_Recuperar dice «te mandamos un código» y el botón es «Enviar código». Con 202 abre NuevaContrasena con el correo (enmascarado en pantalla).
- [ ] NuevaContrasena pide el código de 6 dígitos, la contraseña nueva y su confirmación, y tiene «Reenviar código» (`POST /auth/recuperar` otra vez, 60 s de espera).
- [ ] Código correcto → sesión nueva y entra como hoy (Inicio, Gustos o cuenta en eliminación).
- [ ] 400 → «El código no es válido o venció. Pide uno nuevo.»; el código se limpia y la contraseña se conserva. El mismo texto vale para un correo sin cuenta (el backend no lo distingue).
- [ ] 423 → «Hiciste demasiados intentos. Pide un código nuevo.»; «Cambiar contraseña» se desactiva hasta reenviar.
- [ ] 422 con el campo `password_nuevo` → error bajo la contraseña (8 a 128, letra y número), como hoy.
- [ ] 429 → cuenta atrás con `Retry-After`. Ojo: `recuperar` responde 202 aunque no mande nada por el tope (60 s o 5 al día), así que la app no puede saber si el código salió; el texto dice «Si no te llega en unos minutos, revisa spam o pide otro».

**B. Verificar el correo (nv-91)**

- [ ] 04_RevisaCorreo (se abre desde el aviso de Perfil) muestra el campo de 6 dígitos, «Verificar» y «Reenviar código». Ya no ofrece pegar un enlace.
- [ ] Código correcto, o correo ya verificado (200) → «Correo verificado», refresca el perfil y vuelve a Perfil sin el aviso.
- [ ] 400 y 422 → código no válido; 423 → demasiados intentos, como en A.
- [ ] «Reenviar código» (`POST /auth/reenviar-verificacion`): 60 s de espera; con 429, `Retry-After` (el tope de 10 al día puede dar horas: se muestra en horas y minutos).
- [ ] Al abrir no se manda un código: el registro y el cambio de correo ya lo mandan.

**Comunes**

- [ ] El campo de código acepta solo dígitos, como máximo 6, con teclado numérico. El botón principal se habilita con 6 dígitos (y en A con la contraseña válida y confirmada).
- [ ] Sin red → aviso de sin conexión; lo escrito se conserva.
- [ ] Un enlace viejo (`wherever://restablecer#token=…`, `…/verificar#token=…`) ya no abre ninguna pantalla.

### No-alcance

- La descarga de «mis datos» sigue con enlace (backend nv-94 §2).
- Ofrecer la verificación justo después del registro: hoy se llega desde el aviso de Perfil (nv-08).
- App Links `https` (`APP_LINK_BASE`): ya no hacen falta para estos dos correos; se quita la fila de `docs/revision-jorge.md` si no la usa otra cosa.

### Decisiones

- **D-58a — un componente de código compartido.** `CodeField` en `feature/auth/ui` (6 dígitos, solo números) usado por 04_RevisaCorreo y NuevaContrasena. **Para revisar con Jorge:** no hay maqueta del campo en Figma; se arma con los componentes del sistema de diseño. Si debe vivir en `core/designsystem`, va por Issue.
- **D-58b — recuperar va directo a NuevaContrasena** (`NewPasswordRoute(email)`), sin pasar por 04_RevisaCorreo. Porqué: el código se escribe en la misma pantalla que la contraseña nueva (backend nv-94 §7) y `restablecer` necesita el correo. 04_RevisaCorreo queda solo para verificar. El correo viaja en la ruta como hoy en `CheckEmailRoute` (dato personal, solo en la pila, enmascarado en pantalla).
- **D-58c — se quitan los enlaces del correo:** `EmailLink`, `PendingEmailLink`, VerificarCorreo (`VerifyEmailRoute`), «¿Ya tienes el enlace?» y los hosts `restablecer` y `verificar` del manifiesto. Porqué: los enlaces ya enviados no coinciden con ningún código y vencen solos; dejarlos abriría pantallas que siempre fallan. **Corrección al implementar (2026-11-29):** el filtro `wherever://` del manifiesto solo tenía los hosts `restablecer` y `verificar`; `wherever://canje/{codigo}` es el contenido del QR de canje, no un enlace que abra la app. Por eso se quita el filtro entero. **Toca `navigation/MainViewModel.kt`, `MainActivity.kt` y `AndroidManifest.xml`:** el cambio es solo quitar estos casos, se avisa a Jorge en el PR.
- **D-58d — 400 de estas rutas = código no válido.** Porqué: el backend responde 400 genérico (`apperr.BadRequest`) y `mapApiError` lo da como `AppError.Unknown` con el mensaje de la API. El ViewModel lo traduce al texto propio de `strings.xml`; 422 con `campos` sigue a su campo.

### Estados

Cargando (enviando, verificando, restableciendo), error de código, bloqueado (423), esperando reenvío (60 s o `Retry-After`), sin red y listo.

## 3. Contratos (API y navegación)

Backend `docs/endpoints.md` (nv-04 J1, nv-91, nv-94):

| Método | Ruta | Cuerpo | Auth | Códigos |
|---|---|---|---|---|
| POST | `/api/v1/auth/recuperar` | `{correo}` → 202; código de 15 min, invalida el anterior; 60 s y 5 al día (sin aviso) | no | 202/400/422/429 |
| POST | `/api/v1/auth/restablecer` | `{correo, codigo, password_nuevo, dispositivo?}` → tokens; cierra las otras sesiones | código | 200/400/422/423/429 |
| POST | `/api/v1/auth/verificar-correo` | `{codigo}` → `{correo_verificado: true}` | JWT | 200/400/401/403/422/423/429 |
| POST | `/api/v1/auth/reenviar-verificacion` | — (código nuevo; 60 s y 10 al día, `Retry-After`) | JWT | 202/401/403/429 |

- Navegación: `NewPasswordRoute` pasa a `NewPasswordRoute(email)`; se quita `VerifyEmailRoute`. `CheckEmailRoute(mode, email)` queda solo con `VERIFICATION` (se quita el modo). Cambios en `navigation/Routes.kt`, `WhereverNavHost.kt` y `docs/routes.md`.

## 4. Modelo de datos

- DTO: `ResetPasswordRequestDto(correo, codigo, password_nuevo, dispositivo?)` en lugar de `{token, …}`; `EmailCodeRequestDto(codigo)` en lugar de `EmailTokenRequestDto(token)`.
- Dominio: `AuthRepository.resetPassword(email, code, password)` y `verifyEmail(code)`.
- Sin Room ni migraciones.

## 5. Seguridad y privacidad

- El código y la contraseña no se guardan en disco, no van en rutas, `SavedStateHandle` ni logs (`RedactedLogging`; se agrega `codigo` a los campos redactados si falta).
- La ruta lleva el correo, no el código. Solo HTTPS.
- La app no intenta adivinar ni reintentar códigos sola; respeta 423 y 429.

## 6. Tests / Gates

- Unit: `NewPasswordViewModelTest` (código y contraseña, 400 limpia el código, 423 bloquea hasta reenviar, 422 a su campo, reenviar con 60 s y `Retry-After`, éxito a su destino) y `CheckEmailViewModelTest` en verificación (mismos casos, 200 refresca el perfil). `RecoverViewModelTest`: 202 navega con el correo.
- Data: `AuthRepositoryImplTest` con MockWebServer: los cuerpos exactos `{"correo","codigo","password_nuevo"}` y `{"codigo"}` (este con `Authorization`), y 400/422/423/429 a su `AppError`. `EmailLinksIntegrationTest` y `MainViewModelTest` sin enlaces.
- Security: el código y la contraseña no salen en los logs redactados; `SourceSecurityTest` y `ArchitectureTest` verdes.
- UI: capturas de Roborazzi de 03_Recuperar, 04_RevisaCorreo y NuevaContrasena con código (claro, oscuro, letra grande) y su estado de error.
- Prueba en teléfono contra staging: restablecer con una cuenta QA y verificar con una cuenta nueva o un cambio de correo. Depende de que staging mande correos (ver `docs/pendientes.md`).

## 7. Plan de entrega

Un PR: "feat(nv-58): códigos de 6 dígitos para verificar el correo y restablecer la contraseña". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-30): código hecho; 871 pruebas, ktlint, Android Lint y kover en verde (detekt: CI). En el teléfono contra staging, verificar con código funciona (#37); restablecer (#36) falta probarlo en el teléfono. Pendiente de Osmar; D-58a y D-58c para revisar con Jorge.
