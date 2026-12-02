# NV-89 — Buscar por significado

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [120. Buscar por significado](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-BuscarSignificado). Rama `feat/nv-89-buscar-significado`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario describa lo que quiere («un lugar tranquilo para trabajar con buen café») y reciba lugares parecidos.

## 2. Alcance / No-alcance

### Lo que se vio

La app no usa `GET /lugares/semantica`. Osmar validó 120.

### Historias y criterios de aceptación

- [ ] 120: caja de texto libre con chips «Por significado» y «Por nombre» (este usa la búsqueda normal de 19_Buscar).
- [ ] Resultado: «N lugares parecidos a lo que describes» y tarjetas con nombre, giro, distancia y la descripción corta del lugar.
- [ ] Si la API responde `fuente: reglas`, la app muestra su `aviso` y los resultados igual.

### No-alcance

- Chat con IA.
- Recomendaciones y clima por separado (`/inicio` ya los trae).

### Estados

Fuente degradada (`aviso`), sin resultados, límite de peticiones (429) y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/lugares/semantica?q=&limite=`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Diferencias con el diseño (decisión de Osmar, 2026-12-02: lo que la API no tiene queda fuera)

- **Se adapta:** la API no da la razón de cada resultado (120: «Tranquilo, wifi y mesas con enchufe»), solo `afinidad`; en su lugar va la descripción corta del lugar.
- **Se adapta:** la tarjeta semántica no trae `distancia_m`; la app la calcula con la ubicación del momento y, sin permiso, no la muestra.

## 4. Modelo de datos

DTO de resultado con `afinidad`. Sin Room.

## 5. Seguridad y privacidad

El texto de búsqueda no se registra; la ubicación solo se usa en el teléfono para la distancia.

## 6. Tests / Gates

- Unit: ViewModel con fuente degradada, sin resultados y cambio de modo.
- Data: `PlacesRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: «algo tranquilo para cenar» en Tula.

## 7. Plan de entrega

Un PR: "feat(nv-89): buscar por significado". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
