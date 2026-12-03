# NV-96 — Verificar el correo al registrarse y cuenta borrada en los chats

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> **Origen: prueba en teléfono de Osmar (2026-12-02).** Sin frames nuevos: ajusta 05_Registro y 04_RevisaCorreo (nv-58), 84_DatosPers, 55_Reservar, 45_GrupoChat y ChatAmigo (nv-25, nv-92). Rama `feat/nv-96-verificar-correo-cuenta-borrada`.

## 1. Objetivo

1. Tras registrarse con correo y contraseña no aparecía dónde escribir el código de verificación: 05_Registro iba directo a Gustos y 04_RevisaCorreo solo se abría desde el aviso de Perfil.
2. Tras borrar una cuenta (backend nv-104), sus mensajes podían seguir viéndose con su nombre y foto, y ChatAmigo dejaba escribir hasta que un envío fallaba.

## 2. Alcance / No-alcance

Alcance:
- [x] 05_Registro con correo → 04_RevisaCorreo (`CheckEmailRoute(email, onboarding = true)`) → Gustos. Verificar o «Hacerlo después» siguen a Gustos como raíz; «atrás» equivale a «Hacerlo después». Google llega verificado y no pasa por aquí.
- [x] 84_DatosPers: «Verificar correo» bajo el campo de correo cuando no está verificado.
- [x] 55_Reservar: con 403 `correo_no_verificado`, además del aviso, «Verificar correo» → 04_RevisaCorreo; el correo se toma del perfil guardado.
- [x] 04_RevisaCorreo refresca el perfil al verificar, para que Perfil, Datos personales y Reservar vean `correo_verificado`.
- [x] 45_GrupoChat: la primera página reemplaza en Room los mensajes ya enviados del grupo (pendientes y fallidos se quedan), para que el nombre y la foto viejos de una cuenta borrada no se queden en páginas guardadas.
- [x] ChatAmigo: con `otro` sin `id` la cabecera usa `GenericAvatar` y el campo queda cerrado desde el inicio; si escribir da 404, se consulta `GET /conversaciones` y, si la otra cuenta se borró, la cabecera pasa a «Usuario de Wherever» sin foto. Un mensaje ya enviado sin `autor_id` (vaciado por el borrado) se dibuja del lado de la otra persona, no como mío.

No-alcance:
- Abrir en solo lectura una conversación de «Mensajes» con una cuenta borrada: sigue sin abrirse (nv-93, D-93), con avatar genérico.
- Reproducción contra staging con dos cuentas: no se hizo por pedido de Osmar («hazlo sin pruebas»); queda en `docs/pruebas-telefono.md` #55.

## 3. Contratos (API y navegación)

- `POST /auth/verificar-correo`, `POST /auth/reenviar-verificacion` (sin cambios, nv-58).
- `POST /reservas` y `POST /planes/{id}/reservas` → 403 `{codigo: "prohibido", mensaje: "correo_no_verificado"}` (backend `internal/reservas`).
- Chat de grupo: `autor {nombre: "Usuario de Wherever"}` sin `id` ni `foto_url`. `GET /conversaciones`: `otro` igual. Mensaje directo de una cuenta borrada: `eliminado: true` sin `autor_id` (`PurgeAuthor`).
- Rutas: `CheckEmailRoute(email: String = "", onboarding: Boolean = false)`; `RegisterRoute.onRegistered(email)`.

Decisiones:
- **D-96a.** 04_RevisaCorreo entre 05_Registro y 06_Gustos con «Hacerlo después». La maqueta enlaza 05_Registro → Gustos y 04_RevisaCorreo no tiene «Hacerlo después»; se agrega porque el correo puede tardar y el backend ya exige el correo verificado solo para reservar. **Pendiente de validar con Osmar.** El indicador «Paso N de 3» no cambia: verificar no es un paso del alta.
- **D-96b.** La primera página del chat de grupo reemplaza lo enviado en vez de sumarse. Porqué: la API no manda el id de una cuenta borrada, así que no hay forma de encontrar sus mensajes viejos en Room; lo anterior se vuelve a pedir con el cursor al subir.
- **D-96c.** Sin autor = mío solo si no llegó al servidor. Porqué: el backend vacía y quita el `autor_id` de los mensajes de una cuenta borrada; antes se dibujaban como propios.

## 4. Modelo de datos

Sin migración. `GroupMessageDao.clearSent` y `replaceSent` (`@Transaction`). Nuevos: `CheckEmailUiState.onboarding`, `ReserveUiState.needsEmailVerification`, `DirectChatUiState.otherDeleted` y `readOnly`.

## 5. Seguridad y privacidad

- El correo sigue viajando solo en la ruta y se enmascara en pantalla; desde Reservar se lee del perfil guardado, no viaja.
- De una cuenta borrada no queda nombre ni foto en Room tras el siguiente refresco del chat.
- Sin datos sensibles en logs.

## 6. Tests / Gates

Por pedido de Osmar (2026-12-02, «hazlo sin pruebas») no se agregan pruebas nuevas; se corren las existentes como regresión.
- Unit: suites existentes de `AuthViewModelsTest` (04_RevisaCorreo con `FakeProfileRepository`), `ReservationsViewModelsTest`, `DirectChatViewModelTest`, `GroupChatViewModelTest`.
- Data: `GroupsRepositoryImplTest` y `DirectChatRepositoryImplTest` existentes (MockWebServer).
- Security: `ArchitectureTest`, `SourceSecurityTest`, `MessagesSecurityTest` y `DeletedAccountSecurityTest` existentes.
- Deuda: pruebas de D-96a…c y la prueba en teléfono (#55).

## 7. Plan de entrega

Un PR: "nv-96: verificar el correo al registrarse y cuenta borrada en los chats". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [x] Sin conflicto con constitución

**Estado:** Borrador (2026-12-02), ejecutada en `feat/nv-96-verificar-correo-cuenta-borrada`; falta la firma de Osmar (D-96a) y la prueba en teléfono.
