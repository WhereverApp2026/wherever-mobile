# NV-70 — Entrar con Google

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 03_Login y 05_Registro (botón «Continuar con Google»). Rama `feat/nv-70-google`. **Implementada y probada en teléfono el 2026-12-02; falta la firma.**

## 1. Objetivo

Que «Continuar con Google» funcione: hoy solo avisa «llega pronto» y la API ya acepta `POST /auth/google`.

## 2. Alcance / No-alcance

### Lo que se vio

`GoogleSignIn.kt` y `auth_google_soon` muestran el aviso; `GoogleSignInBlockTest` lo fija.

### Historias y criterios de aceptación

- [x] El botón usa Credential Manager con «Sign in with Google» y manda el `id_token` a `POST /auth/google` con `dispositivo` (`GoogleCredentialPicker.kt`, `AuthRepositoryImpl.signInWithGoogle`).
- [x] Una cuenta nueva completa fecha de nacimiento y términos (los pide la API) antes de entrar; una existente entra directo (hoja «Completa tu registro» en `GoogleSignIn.kt`, `GoogleSignInViewModel`).
- [x] Cancelar el selector deja al usuario en 03_Login sin error (también cerrar la hoja de registro).
- [x] Se quita `auth_google_soon` y se reescribe `GoogleSignInBlockTest`.

### No-alcance

- Facebook y contactos (07_EncuentraAmigos), que siguen diferidos.
- Vincular Google a una cuenta de correo ya existente desde Ajustes.

### Estados

Selector abierto, enviando, faltan datos (nueva cuenta), error de Google, error de API y sin red.

### Depende de

ID de cliente OAuth de Android y web en Google Cloud (lo da el equipo; no va en el repo). El web va en `local.properties` como `GOOGLE_WEB_CLIENT_ID` (o `WHEREVER_GOOGLE_WEB_CLIENT_ID` en la CI; `GOOGLE_WEB_CLIENT_ID_RELEASE` opcional para release). Vacío, la app compila y el botón dice que no está disponible. El de Android no se configura en la app: Google lo reconoce por el paquete y la SHA-1 de la firma.

### Decisiones (2026-12-02)

- **D-70a.** Un `GoogleSignInViewModel` propio para el bloque compartido de 03_Login y 05_Registro, en vez de repartir la lógica entre `LoginViewModel` y `RegisterViewModel`. Porqué: el mismo flujo vive en las dos pantallas y así se prueba una vez.
- **D-70b.** La cuenta nueva se completa en una hoja sobre la pantalla (fecha con el mismo calendario de 05_Registro y los mismos términos), sin ruta nueva. Porqué: el `id_token` no puede viajar en una ruta y la maqueta no tiene frame para este paso.
- **D-70c.** El `id_token` vive solo en memoria del ViewModel mientras la hoja está abierta y se reenvía igual con `fecha_nacimiento`, `acepta_terminos`, `version_terminos` (`BuildConfig.TERMS_VERSION`) y `promociones_correo: false` (como el registro). Cerrar la hoja lo olvida. Sin red, 429 o 5xx, la hoja queda abierta para reintentar; 401 o 409 la cierran.
- **D-70d.** El 422 `registro_incompleto` (`codigo` `validacion`) se traduce en el repositorio a `GoogleSignInResult.NeedsSignup`, sin tocar `AppError`. Un 422 con `campos` (menor de edad) se muestra en la hoja.
- **D-70e.** Textos propios para 401 («Google no confirmó tu cuenta») y 409 `cuenta_vinculada`, porque ahí el `mensaje` de la API es un código. El resto usa el mensaje de la API, como en todo el proyecto.
- **D-70f.** Credential Manager + `googleid` como excepción E-09 de la constitución, pendiente de firma de Osmar.

## 3. Contratos (API y navegación)

- `POST /api/v1/auth/google` `{id_token, dispositivo{modelo, sistema, app_version}, fecha_nacimiento?, acepta_terminos?, version_terminos?, promociones_correo?}` → misma respuesta de tokens que el login (200 cuenta existente o vinculada, 201 cuenta nueva). 401 token inválido; 409 `cuenta_vinculada`; 422 `registro_incompleto` con `campos[]`; 400 campo de más; 429 (10/min por IP); 503 sin `GOOGLE_CLIENT_ID` o con Google caído.
- Audiencia: el backend valida `aud` = `GOOGLE_CLIENT_ID` (`internal/auth/google.go`), es decir, el ID de cliente **web** que la app pasa como `serverClientId`.
- Navegación: sin rutas nuevas. Al entrar, 03_Login y 05_Registro siguen `PostAuthDestination` (Inicio, Gustos o Eliminación pendiente); `LoginRoute` recibe `onHelp` para los enlaces de términos de la hoja.

Fuente: `docs/endpoints.md` del backend (`origin/main`, 2026-12-02), copiado a `docs/routes.md` («Contrato de entrar con Google»).

## 4. Modelo de datos

`GoogleLoginRequestDto` (su `toString()` no muestra el token); en el dominio, `GoogleSignup`, `GoogleSignInResult` y `GoogleSignInConfig`. Los tokens se guardan igual que en el login (almacén cifrado) y se registra el teléfono para push. Sin Room.

## 5. Seguridad y privacidad

El `id_token` no se registra ni se guarda; el ID de cliente web sale de `BuildConfig` por variante. Edad mínima y términos como en el registro.

## 6. Tests / Gates

- Unit: ViewModel (cuenta nueva, existente, cancelación, error): `GoogleSignInViewModelTest`.
- Data: `AuthRepositoryImplTest` con MockWebServer para `auth/google` (cuerpo exacto; 200, 201, 401, 409, 422 y 503).
- Security: `SourceSecurityTest` (dónde aparece el `id_token`, sin logs ni almacenamiento; ID de cliente solo desde `BuildConfig`) y `ArchitectureTest`; el token no aparece en logs.
- UI: `GoogleSignInBlockTest` (botón, error y hoja de registro).
- Teléfono: entrar con una cuenta de Google de prueba en staging. Hecho el 2026-12-02 (`docs/pruebas-telefono.md` #49): cancelar, cuenta nueva (422 → hoja → 201 → Gustos), menor de edad bloqueado y cuenta existente (200 directo). Sin probar: 409.

## 7. Plan de entrega

Un PR: "feat(nv-70): entrar con Google". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-02): implementada en `feat/nv-70-google`, compuertas locales verdes y probada en el Xiaomi contra staging (`docs/pruebas-telefono.md` #49). Falta la firma de Osmar (spec y E-09).
