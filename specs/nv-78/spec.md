# NV-78 — Lugar: amigos que fueron y galería de postales

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 33_Detalle (amigos) y `Detalle · *`. Rama `feat/nv-78-lugar-amigos-postales`. **Implementada (2026-12-06).**

## 1. Objetivo

Que la ficha del lugar muestre qué amigos lo tienen en un plan y las postales públicas de sus clientes.

## 2. Alcance / No-alcance

### Lo que se vio

33_Detalle tiene el bloque de amigos y fotos, pero la app no llama `GET /lugares/{id}/amigos` ni `GET /lugares/{id}/postales`.

### Historias y criterios de aceptación

- [x] 33_Detalle muestra avatares y conteo de amigos (`degradado` oculta el bloque sin error).
- [x] La galería abre las postales públicas paginadas.

### No-alcance

- Subir fotos del lugar desde la ficha.

### Estados

Sin amigos, sin postales, degradado y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/lugares/{id}/amigos`.
- `GET /api/v1/lugares/{id}/postales`.

Fuente: `docs/endpoints.md` del backend (`main`, 2026-12-06), copiadas a `docs/routes.md` («Contrato de amigos y postales del lugar (nv-78)»).

Navegación: `PlacePostcardsRoute(placeId, placeName)` desde «Ver todas las postales» de 33_Detalle.

## 4. Modelo de datos

`PlaceFriendsDto` y `PlacePostcardDto` (con `autor`) en `feature/places/data/PlaceSocialApi.kt`. Sin Room.

### Decisiones

- **D-78a** Repositorio aparte, `PlaceSocialRepository`, con su propio DTO de postal. Porqué: el `PostcardDto` de `feature/memories` es el de mis postales y no trae `autor`; importar datos de otra funcionalidad rompe la regla de capas.
- **D-78b** La ficha oculta el bloque de amigos sin amigos, con `degradado` o con error, y la tira de postales si no hay ninguna; nada de eso muestra error. La tira trae 6 y la galería pagina de 20 con «Ver más postales». Porqué: son extras de la ficha y la spec pide que `degradado` no se note.
- **D-78c** `foto_url: ""` (staging lo manda así) cuenta como sin foto y sale la inicial; una postal sin `imagen_url` no se dibuja.

## 5. Seguridad y privacidad

Solo amigos aceptados; la API filtra cuentas no activas y bloqueos.

## 6. Tests / Gates

- Unit: `PlacesViewModelsTest` (ficha con amigos y postales; sin amigos, degradado y con error) y `PlacePostcardsViewModelTest` (páginas sin repetir, vacía, error al abrir y al paginar).
- Data: `integration/PlaceSocialIntegrationTest` con MockWebServer (rutas, cursor, `autor`, `degradado`, 404, `foto_url` vacía y postal sin imagen).
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA A con un plan en Café Madero; QA B abre la ficha.

## 7. Plan de entrega

Un PR: "feat(nv-78): lugar: amigos que fueron y galería de postales". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), implementada y probada en el teléfono el 2026-12-06 (`docs/pruebas-telefono.md` #77) salvo la galería con postales (staging no tiene públicas).
