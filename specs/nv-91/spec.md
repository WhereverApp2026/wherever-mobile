# NV-91 — Administración de la plataforma (decidir dónde vive)

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo: sin frame en Figma.** Frames: Ninguno. El canvas validado por Osmar (112 a 122) no trae pantallas de administración, y el inventario (`docs/avance.md`) deja fuera EP-16. Rama `feat/nv-91-administracion`. **Sin ejecutar.**

## 1. Objetivo

Dar al rol `administrador` una forma de operar sin llamar a la API a mano: aprobar negocios, asignar el Sello, moderar, ver reportes y errores, e importar el catálogo.

## 2. Alcance / No-alcance

### Lo que se vio

Para aprobar Café Prueba QA hubo que llamar la API directamente; en la cola de moderación esperan 2 elementos.

### Historias y criterios de aceptación

- [ ] **D-91a (decisión del equipo):** pantallas en esta app con el rol `administrador`, o un panel web aparte. Hasta decidir, esta spec no se programa.
- [ ] Revisar negocios (`GET /admin/negocios`, `PATCH .../revision` con `If-Match`) y ver documentos con motivo (`GET /admin/negocios/{id}/documentos/{tipo}?motivo=`).
- [ ] Asignar o quitar el Sello (`PUT /admin/negocios/{id}/sello`).
- [ ] Cola de moderación y reglas (`/admin/moderacion`, `/admin/moderacion/reglas`).
- [ ] Reportes de negocios (`/admin/reportes-negocio`) y registro de errores (`GET /admin/errores`).
- [ ] Importar el catálogo (`POST /admin/negocios/importar`), mejor desde web por el archivo.

### No-alcance

- Crear administradores desde la app.

### Estados

Colas vacías, conflicto de versión (409) y error.

### Depende de

Decisión D-91a del equipo.

## 3. Contratos (API y navegación)

- Las 16 rutas `/api/v1/admin/*` de `docs/endpoints.md` del backend.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Sin Room; nada de administración se guarda en el teléfono.

## 5. Seguridad y privacidad

Ver documentos exige motivo y queda en `accesos_expediente`. Si va en la app: pantallas solo con rol `administrador`, `FLAG_SECURE` en documentos y sin caché. Si va en web: CORS de un solo origen y sesión corta.

## 6. Tests / Gates

- Unit: según D-91a.
- Data: repositorio admin con MockWebServer (si va en la app).
- Security: un consumidor o comerciante no llega a ninguna pantalla admin; `FLAG_SECURE` en documentos.
- Teléfono: aprobar un negocio QA y moderar un elemento.

## 7. Plan de entrega

Un PR: "feat(nv-91): administración de la plataforma (decidir dónde vive)". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
