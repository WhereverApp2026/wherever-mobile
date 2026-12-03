# NV-92 — Cuenta borrada al momento y autores anónimos

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> **Origen: cambio de contrato del backend** (wherever-backend nv-104, rama `nv-104-borrado-instantaneo`, 2026-12-02): borrar la cuenta es inmediato y quien tenía relación con ella la ve como «usuario no encontrado». Sin frames nuevos: ajusta EliminarCuenta (nv-15), 45_GrupoChat, ChatAmigo (nv-25) y 25_PerfilAmigo (nv-20). Rama `feat/nv-92-cuenta-borrada`.

## 1. Objetivo

Que la app siga al backend cuando una cuenta se borra: la propia se borra al momento y sin plazo para cancelar, y la de otra persona aparece como «Usuario de Wherever» o «persona no encontrada», sin errores ni pantallas rotas.

## 2. Alcance / No-alcance

### Lo que se vio

- `DELETE /usuarios/yo` ya no responde 202 `{eliminar_en}`, sino 204 sin cuerpo: la app esperaba un cuerpo.
- `POST /usuarios/yo/cancelar-eliminacion` ya no existe: la pantalla «Tu cuenta se eliminará» y su botón llevaban a un 404.
- En el chat de grupo el autor borrado llega como `autor{nombre}` sin `id`: el DTO exigía `id` y la página entera no se leía.
- En `GET /conversaciones` la otra cuenta borrada llega como `otro{nombre}` sin `id` (antes `null`).

### Historias y criterios de aceptación

- [x] EliminarCuenta: con 204 la app borra tokens y datos locales y vuelve a Bienvenida (D-92b). Los textos dicen que el borrado es inmediato y no se puede deshacer.
- [x] EliminarCuenta: con 409 `reservas_futuras` explica que primero hay que atender o cancelar las reservaciones próximas del negocio y ofrece «Ir a mi negocio» (modo negocio, D-92c). No borra nada.
- [x] Se quita «Cancelar eliminación»: pantalla, ruta `DeletionPendingRoute`, ViewModel, API, repositorio, pruebas y textos; también «Tienes 30 días» de Ayuda.
- [x] Una sesión cuyo perfil aún trae `eliminar_en` (cuenta en borrado) se cierra en el arranque y va a Bienvenida (D-92a).
- [x] 45_GrupoChat: el autor anónimo se muestra con «Usuario de Wherever» y avatar genérico; no cuenta como mensaje propio ni abre perfil (D-92d).
- [x] ChatAmigo: si escribir da 404 (la otra cuenta ya no está), el mensaje queda sin enviar y sin «Reintentar», y el campo de texto se cambia por el aviso «Esta cuenta ya no está disponible» (D-92e). El historial se sigue leyendo.
- [x] ChatAmigo: `otro` sin `id` se acepta; la conversación usa el nombre que mande la API.
- [x] 25_PerfilAmigo: 404 muestra «Persona no encontrada» con «Volver» y sin «Reintentar» (D-92f).
- Reseñas: sin cambio (`nombre_usuario` ya era «Usuario de Wherever»).

### No-alcance

- La lista de conversaciones (`GET /conversaciones`): la app aún no la usa; la hace nv-87, que debe mostrar el `otro` anónimo con avatar genérico y sin abrir perfil.
- Cerrar la cuenta Express de Stripe (backend, otra spec).

### Estados

Borrando, 409 con reservas, error, sin red; chat con la otra cuenta borrada; perfil no encontrado.

### Depende de

wherever-backend nv-104 desplegado en staging.

## 3. Contratos (API y navegación)

- `DELETE /api/v1/usuarios/yo` `{confirmacion: "ELIMINAR"}` → **204 sin cuerpo**; 409 `{codigo: "conflicto", mensaje: "reservas_futuras"}`; 400/401/403/422.
- `POST /api/v1/usuarios/yo/cancelar-eliminacion` → **retirada**.
- `GET /api/v1/grupos/{id}/mensajes` → autor borrado = `autor{nombre: "Usuario de Wherever"}` sin `id` ni `foto_url`; aviso del sistema = sin `autor`.
- `GET /api/v1/conversaciones` → `otro{nombre: "Usuario de Wherever"}` sin `id` ni foto; escribir (`POST /conversaciones/{id}/mensajes`) da 404.
- `GET /api/v1/personas/{id}` de una cuenta borrada → 404 «persona no encontrada», igual que un id que nunca existió.
- Navegación: se retira `DeletionPendingRoute`; EliminarCuenta navega a `WelcomeRoute` (204) o `BusinessHomeRoute` (409). Registro en `docs/routes.md`.

### Decisiones

- **D-92a.** `eliminar_en` se conserva en el perfil y en Room solo como señal de «borrado en curso» (cuentas que quedaron pendientes con el plazo viejo, o un token vivo en otro teléfono): en el arranque se cierra la sesión local. Porqué: el backend aún lo manda en `GET /usuarios/yo`, y quitar la columna exigía una migración de Room sin ganancia.
- **D-92b.** Tras borrar, Bienvenida en lugar de Login. Porqué: la cuenta ya no existe; Login invitaba a entrar con ella.
- **D-92c.** El 409 se reconoce por `mensaje == "reservas_futuras"`; «Ir a mi negocio» abre `BusinessHomeRoute`, que activa el modo negocio y deja ver la pestaña Reservas.
- **D-92d.** Mensaje anónimo = sin `id` de autor, con nombre y que no es del sistema. Porqué: un pendiente propio tampoco trae `id`, pero no trae nombre.
- **D-92e.** Sin reintentos tras el 404: reintentar daría el mismo 404.
- **D-92f.** «Persona no encontrada» sin reintentar: el backend no distingue una cuenta borrada de un id inexistente, y reintentar no cambia nada.

## 4. Modelo de datos

Sin cambios en Room (D-92a). `MessageAuthorDto.id` y `DirectPersonDto.id` pasan a opcionales; se borra `DeleteAccountResponseDto`. Nuevos: `ChatMessage.anonymous`, `DirectChatUiState.closed` y `PersonUiState.notFound`.

## 5. Seguridad y privacidad

- Tras el 204 se borran tokens, perfil en Room, mensajes guardados y preferencias locales (`clearLocalSession`).
- El autor anónimo no tiene id navegable: la app no puede abrir su perfil.
- EliminarCuenta sigue con `FLAG_SECURE`.

## 6. Tests / Gates

- Unit: `SettingsViewModelsTest` (204 → sesión limpia y evento; 409 `reservas_futuras` → aviso y acceso al negocio; otro 409 → mensaje de la API); `MainViewModelTest` (perfil con `eliminar_en` → sesión cerrada y Bienvenida); `DirectChatViewModelTest` (404 al enviar → `closed`, sin reintento); `PersonViewModelTest` (404 → `notFound`); `GroupChatViewModelTest` (anónimo no es propio).
- Data: `ProfileRepositoryImplTest` y `ProfileIntegrationTest` con MockWebServer (204 sin cuerpo; 409 `reservas_futuras`); `GroupsRepositoryImplTest` (página con autor sin `id`); `DirectChatRepositoryImplTest` (`otro` sin `id`).
- Security: `ArchitectureTest` y `SourceSecurityTest`; `DeletedAccountSecurityTest`: la ruta `cancelar-eliminacion` no queda en el código y tras el 204 no quedan tokens.
- Teléfono (pendiente, `docs/pruebas-telefono.md`): borrar una cuenta de prueba con y sin reservas futuras; ver su mensaje en un grupo y su perfil desde otra cuenta.

## 7. Plan de entrega

Un PR: "feat(nv-92): cuenta borrada al momento y autores anónimos". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [x] Sin conflicto con constitución

**Estado:** Borrador (2026-12-02), ejecutada en `feat/nv-92-cuenta-borrada`; falta la firma de Osmar y la prueba en teléfono.
