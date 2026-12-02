# NV-86 — Eventos del negocio: lista, crear y detalle

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [116. Eventos del negocio](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegEventos) y [117. Nuevo evento](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegEvento); el detalle para el cliente reutiliza la tarjeta de evento de Inicio. Rama `feat/nv-86-eventos`. **Sin ejecutar.**

## 1. Objetivo

Que el negocio publique eventos y el cliente abra su detalle.

## 2. Alcance / No-alcance

### Lo que se vio

La app lista eventos en Inicio, pero no abre `GET /eventos/{id}` ni crea, edita o borra. Osmar validó 116 y 117.

### Historias y criterios de aceptación

- [ ] 116 «Eventos»: pestañas Próximos, Pasados y Borradores; cada tarjeta con día, hora y estado (Publicado o Borrador).
- [ ] 117 «Nuevo evento»: foto, nombre, fecha, hora, descripción y precio («Gratis» = 0); «Publicar evento» hace `POST /eventos`.
- [ ] Abrir un evento propio permite editarlo (`PATCH` con `If-Match`), cancelarlo (`estado: cancelado`) o borrarlo.
- [ ] Tocar un evento en Inicio abre su detalle con `GET /eventos/{id}`.

### No-alcance

- Venta de boletos.
- Eventos de usuarios sin negocio.

### Estados

Borrador, en revisión, publicado, cancelado, sin eventos y error.

### Depende de

Decidir la brecha de cupo con el backend.

## 3. Contratos (API y navegación)

- `GET /api/v1/eventos/{id}`.
- `POST`, `PATCH` y `DELETE /api/v1/eventos[/{id}]`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Brechas entre el diseño y la API

- **Cupo y «apuntados»** (116: «18 apuntados de 40»; 117: «Cupo 40 personas»): la API de eventos no tiene cupo ni registro de asistentes. Se dejan fuera o se pide al backend `cupo` y `POST /eventos/{id}/apuntarme`.
- **Fin del evento**: la API pide `inicio` y `fin`; el diseño solo pide fecha y hora. Se propone duración por omisión de 2 horas, editable.

## 4. Modelo de datos

`EventDto` ampliado (`estado`, `version`). Sin Room.

## 5. Seguridad y privacidad

Solo quien lo creó o el dueño del negocio edita; textos moderados en el servidor.

## 6. Tests / Gates

- Unit: ViewModels de 116 (pestañas) y 117 (validación de fecha y precio).
- Data: repositorio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA publica un evento y QA B lo abre desde Inicio.

## 7. Plan de entrega

Un PR: "feat(nv-86): eventos del negocio: lista, crear y detalle". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
