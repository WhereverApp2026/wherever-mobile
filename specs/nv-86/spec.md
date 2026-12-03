# NV-86 — Eventos del negocio: lista, crear y detalle

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [116. Eventos del negocio](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegEventos) y [117. Nuevo evento](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-NegEvento); el detalle para el cliente reutiliza la tarjeta de evento de Inicio. Rama `feat/nv-86-eventos`. **Implementada en parte (2026-12-02); falta el teléfono.**

## 1. Objetivo

Que el negocio publique eventos y el cliente abra su detalle.

## 2. Alcance / No-alcance

### Lo que se vio

La app lista eventos en Inicio, pero no abre `GET /eventos/{id}` ni crea, edita o borra. Osmar validó 116 y 117.

### Historias y criterios de aceptación

- [ ] 116 «Eventos»: pestañas Próximos, Pasados y Borradores; cada tarjeta con día, hora y estado (Publicado o Borrador), sin «apuntados». **Parcial: solo próximos publicados (D-86a), sin pestañas.**
- [x] 117 «Nuevo evento»: foto, nombre, fecha, hora, descripción y precio («Gratis» = 0), sin cupo; «Publicar evento» hace `POST /eventos`.
- [x] Abrir un evento propio permite editarlo (`PATCH` con `If-Match`), cancelarlo (`estado: cancelado`) o borrarlo.
- [x] Tocar un evento en Inicio abre su detalle con `GET /eventos/{id}`.

### No-alcance

- Venta de boletos.
- Eventos de usuarios sin negocio.

### Estados

Borrador, en revisión, publicado, cancelado, sin eventos y error.

### Depende de

Rutas que faltan en el backend: ver «Decisiones al implementar» en §3.

## 3. Contratos (API y navegación)

- `GET /api/v1/eventos/{id}`.
- `POST`, `PATCH` y `DELETE /api/v1/eventos[/{id}]`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Diferencias con el diseño (decisión de Osmar, 2026-12-02: lo que la API no tiene queda fuera)

- **Fuera:** cupo y «apuntados» (116: «18 apuntados de 40»; 117: «Cupo 40 personas»). La API de eventos no los tiene.
- **Se adapta:** la API pide `inicio` y `fin` y el diseño solo pide fecha y hora; la app manda `fin` = inicio + 2 horas.

### Decisiones al implementar (2026-12-02)

- **D-86a (falta en el backend, confirmado en `internal/eventos`, 2026-12-02):** no hay ruta para listar borradores, en revisión ni pasados del negocio. 116 usa `GET /eventos` alrededor del negocio (100 m, 30 días, 50) y filtra por `negocio_id`. El usuario aprobó el 2026-12-02 hacer solo lo que la API permite. Hace falta un `GET /negocios/{id}/eventos?estado=`.
- **D-86b:** 117 siempre publica (sin «Borrador») y acepta hasta 30 días adelante. Porqué: lo demás no se podría volver a encontrar.
- **D-86c:** se manda `tipo: evento`, porque 117 no pide el tipo. Editar, cancelar y borrar se abren desde 116, no desde el detalle de Inicio.
- `PATCH` manda solo lo que cambió: un texto reenviado vuelve a pasar por moderación.

## 4. Modelo de datos

`EventDto` ampliado (`estado`, `version`). Sin Room.

## 5. Seguridad y privacidad

Solo quien lo creó o el dueño del negocio edita; textos moderados en el servidor.

## 6. Tests / Gates

- Unit: ViewModels de 116 (pestañas) y 117 (validación de fecha y precio).
- Data: repositorio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA publica un evento y QA B lo abre desde Inicio.

Archivos reales:

- Unit: `EventsViewModelsTest`.
- Data: `EventsIntegrationTest`.
- Capturas en `ScreenshotTest`.
- Teléfono: **pendiente** (`docs/pruebas-telefono.md` #61).

## 7. Plan de entrega

Un PR: "feat(nv-86): eventos del negocio: lista, crear y detalle". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-02): implementada en parte; pruebas JVM, ktlint y detekt verdes en local; lo demás, en la CI del PR. Faltan la prueba en teléfono, cotejar con el canvas y la revisión de Osmar.
