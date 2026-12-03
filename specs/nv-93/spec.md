# NV-93 — Mensajes con amigos a un toque

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Pedido de Osmar (2026-12-02): que los mensajes con amigos sean más fáciles de alcanzar. **Origen: mejora de navegación**, sin pantalla nueva de Figma; la lista usa las filas de 24_Amigos y el chat sigue siendo ChatAmigo. Rama `feat/nv-93-mensajes-acceso`. Toma de nv-87 la lista de conversaciones; nv-87 queda con las opciones de un mensaje (118).

## 1. Objetivo

Llegar a un chat con un amigo en uno o dos toques: hoy solo se abre desde su perfil (Perfil → Amigos → amigo → «Mensaje», cuatro toques) y no hay dónde ver las conversaciones ni cuántos mensajes faltan por leer.

## 2. Alcance / No-alcance

### Lo que se vio

- `DirectChatRoute` solo se navega desde `PersonScreen` («Mensaje»). La app no llama `GET /conversaciones`.
- La maqueta (10_Inicio, 24_Amigos, 44_MisGrupos) no tiene acceso a mensajes. Osmar eligió (2026-12-02, D-93a): un icono de mensajes en Inicio junto a la campana, con el número de no leídos, y una burbuja por amigo en 24_Amigos. La pestaña «Mensajes» en 44_MisGrupos que planeaba nv-87 no se hace.

### Historias y criterios de aceptación

- [x] 10_Inicio: junto a la campana, un botón de mensajes en círculo translúcido con el total de `no_leidos` (tope «99+»); al tocarlo abre «Mensajes». Se refresca cada vez que Inicio vuelve a primer plano.
- [x] «Mensajes»: las conversaciones de `GET /conversaciones` (la más reciente primero) con foto o inicial, nombre, vista previa del último mensaje («Tú: » si es mío, «Mensaje eliminado» si se borró), hora y el número de no leídos. Tocar una abre ChatAmigo con esa persona.
- [x] Conversación con una cuenta borrada (backend nv-104: `otro{nombre: "Usuario de Wherever"}` sin `id` ni foto) o `otro: null`: se ve con ese nombre (o «Cuenta eliminada»), avatar genérico, sin vista previa, y no abre nada.
- [x] 24_Amigos, pestaña Amigos: cada fila lleva una burbuja «Enviar mensaje» que abre ChatAmigo sin pasar por el perfil. El perfil conserva su botón «Mensaje».
- [x] «Mensajes» trae «Amigos» en la barra para empezar una conversación nueva.

### No-alcance

- Reacciones, copiar y borrar mensajes (nv-87, pantalla 118).
- Contador en vivo: el número se pide al volver a Inicio y al abrir la lista, sin sondeo.

### Estados

Cargando (esqueleto), error con reintento, vacío («Aún no tienes mensajes» con «Ver amigos») y la cuenta eliminada.

### Depende de

Ninguna en el backend: `GET /conversaciones` ya está en staging (backend nv-87).

## 3. Contratos (API y navegación)

- `GET /api/v1/conversaciones` → `{items[{id, otro{id, nombre, nombre_usuario?, foto_url?} o null, ultimo_mensaje{texto, autor_id?, eliminado, creado_en} o null, no_leidos, creada_en}]}`, hasta 100, sin las de personas bloqueadas.
- Navegación: `MessagesRoute` (Inicio → Mensajes → ChatAmigo) y `FriendsRoute` → `DirectChatRoute(personId, personName)`.

Fuente: `docs/endpoints.md` del backend; copiado a `docs/routes.md`.

## 4. Modelo de datos

`ConversationSummary` (dominio) sale de `ConversationDto` con `ultimo_mensaje` y `no_leidos`. Sin Room: se lee con red como ChatAmigo (D43).

## 5. Seguridad y privacidad

- La vista previa de un mensaje borrado nunca muestra texto (el backend lo vacía; la app pone «Mensaje eliminado»).
- Una conversación con una cuenta borrada no navega ni muestra foto ni su último mensaje; el nombre es el anónimo que manda el backend.
- Nada de los mensajes va a logs.

## 6. Tests / Gates

- Unit: `MessagesViewModelTest`: carga, vacío, error, reintento, cuenta eliminada no abre y el número de Inicio (`UnreadMessagesViewModel`: suma, sin red se queda el último).
- Data: `DirectChatIntegrationTest` con MockWebServer: `GET /conversaciones` con vista previa, mensaje borrado, `otro: null` y foto vacía.
- Security: `MessagesSecurityTest`: la cuenta eliminada no abre chat ni enseña nombre, y lo borrado no muestra texto; `ArchitectureTest` y `SourceSecurityTest` siguen verdes.
- Capturas: `mensajes` y `mensajes_vacio` (claro, oscuro y chica con letra grande); se regraban las de 10_Inicio por el botón nuevo.
- Teléfono: QA A con QA B: el número aparece en Inicio, la lista abre el chat y la burbuja de Amigos también.

## 7. Plan de entrega

Un PR: "feat(nv-93): mensajes con amigos a un toque". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [x] Revisor: Osmar — fecha: 2026-12-02 (eligió la ruta D-93a; la spec queda en Borrador hasta su revisión del PR)
- [ ] CHECKLIST_PR.md OK
- [x] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Osmar, 2026-12-02).
