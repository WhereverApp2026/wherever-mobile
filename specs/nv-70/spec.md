# NV-70 — Entrar con Google

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 03_Login y 05_Registro (botón «Continuar con Google»). Rama `feat/nv-70-google`. **Sin ejecutar.**

## 1. Objetivo

Que «Continuar con Google» funcione: hoy solo avisa «llega pronto» y la API ya acepta `POST /auth/google`.

## 2. Alcance / No-alcance

### Lo que se vio

`GoogleSignIn.kt` y `auth_google_soon` muestran el aviso; `GoogleSignInBlockTest` lo fija.

### Historias y criterios de aceptación

- [ ] El botón usa Credential Manager con «Sign in with Google» y manda el `id_token` a `POST /auth/google` con `dispositivo`.
- [ ] Una cuenta nueva completa fecha de nacimiento y términos (los pide la API) antes de entrar; una existente entra directo.
- [ ] Cancelar el selector deja al usuario en 03_Login sin error.
- [ ] Se quita `auth_google_soon` y se reescribe `GoogleSignInBlockTest`.

### No-alcance

- Facebook y contactos (07_EncuentraAmigos), que siguen diferidos.
- Vincular Google a una cuenta de correo ya existente desde Ajustes.

### Estados

Selector abierto, enviando, faltan datos (nueva cuenta), error de Google, error de API y sin red.

### Depende de

ID de cliente OAuth de Android y web en Google Cloud (lo da el equipo; no va en el repo).

## 3. Contratos (API y navegación)

- `POST /api/v1/auth/google` → misma respuesta de tokens que el login.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`GoogleLoginRequestDto`; los tokens se guardan igual que en el login (almacén cifrado).

## 5. Seguridad y privacidad

El `id_token` no se registra ni se guarda; el ID de cliente web sale de `BuildConfig` por variante. Edad mínima y términos como en el registro.

## 6. Tests / Gates

- Unit: ViewModel (cuenta nueva, existente, cancelación, error).
- Data: `AuthRepositoryImplTest` con MockWebServer para `auth/google`.
- Security: `SourceSecurityTest` y `ArchitectureTest`; el token no aparece en logs.
- Teléfono: entrar con una cuenta de Google de prueba en staging.

## 7. Plan de entrega

Un PR: "feat(nv-70): entrar con Google". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
