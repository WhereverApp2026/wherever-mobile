# NV-84 — Búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 19_Buscar, 31_Filtros («Ver N lugares») y 35_Favoritos. Rama `feat/nv-84-buscar-filtros`. **Implementada (2026-12-04)**; falta el teléfono.

## 1. Objetivo

Que buscar sea más rápido y que los filtros digan cuántos lugares quedan antes de aplicarlos.

## 2. Alcance / No-alcance

### Lo que se vio

La app no usa `GET /lugares/autocompletar`, `GET /lugares/conteo`, `DELETE /lugares/recientes` ni `GET /favoritos/buscar`.

### Historias y criterios de aceptación

- [x] 19_Buscar sugiere lugares desde 2 letras (con espera de 300 ms) con `lugares/autocompletar`. Salen arriba de los resultados, aunque también estén en ellos (D-84d), y abren la ficha.
- [x] 31_Filtros actualiza «Ver N lugares» con `lugares/conteo` al cambiar un filtro (D-84b).
- [x] «Borrar vistos» llama `DELETE /lugares/recientes`; está en Explorar, junto a «Vistos recientemente» (D-84a).
- [x] 35_Favoritos tiene buscador con `favoritos/buscar`.

**D-84a:** los vistos («Vistos recientemente», `GET /lugares/recientes`) se muestran en Explorar, no en 19_Buscar; 19_Buscar solo tiene las búsquedas recientes, que ya se borraban con `DELETE /busquedas/recientes`. «Borrar vistos» va donde están los vistos. Se quitan al instante y vuelven con aviso si la API falla.

**D-84b:** 31_Filtros no existía: Explorar aplicaba cada pastilla al momento. Se agrega la hoja desde una pastilla «Filtros» (dice «Filtros · N» con N puestos) con distancia, tipo, presupuesto, «Abierto ahora» y «Con Sello». Lo que se arma no cambia la lista hasta «Ver N lugares»; «Limpiar» deja el orden; cerrar descarta. Las pastillas rápidas se quedan. Fuera: el filtro de cupón (nv-79) y «Ver en mapa» de la maqueta (32_ExpMapa ya se abre con «Ver mapa»).

**D-84c:** con texto escrito en Explorar la lista viene de `GET /lugares/buscar` y los filtros se aplican sobre esa página; el conteo daría otro número, así que no se cuenta y el botón dice «Ver lugares».

**D-84d (tras el teléfono, 2026-12-04):** las sugerencias ya no se quitan cuando también están en los resultados. Con un texto común («caf») las 8 sugerencias venían en los 20 resultados y no salía ninguna; además desaparecían justo al llegar la búsqueda. Se muestran hasta 5, siempre que haya texto de 2 letras o más.

### No-alcance

- Búsqueda por significado (nv-89).

### Estados

Sin sugerencias (no se muestra nada), conteo aproximado (`exacto: false` → «Ver 1000+ lugares»), cero («Ningún lugar con estos filtros», botón apagado), error del conteo («Ver lugares» sin número), sin coincidencias en favoritos y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/lugares/autocompletar`.
- `GET /api/v1/lugares/conteo`.
- `DELETE /api/v1/lugares/recientes`.
- `GET /api/v1/favoritos/buscar`.

Fuente: `docs/endpoints.md` del backend; copiadas a `docs/routes.md` («Contrato de autocompletar, conteo de filtros, borrar vistos y buscar en favoritos (nv-84)»). Probadas contra staging el 2026-12-04: `autocompletar?q=caf` da 8 cafeterías; `q` de una letra = 422; `conteo` sin filtros = `{total: 82, exacto: true}`; `favoritos/buscar` = `{items: []}` para QA A, que no tiene favoritos.

## 4. Modelo de datos

`SuggestionsDto`/`PlaceSuggestion`, `PlaceCountDto`/`PlaceCount` y `FavoritePageDto` (el de `GET /favoritos`). Estado de la hoja: `FilterSheet(draft, count, counting)` en `ExploreUiState`. Sin Room.

## 5. Seguridad y privacidad

El texto de búsqueda no se registra en logs: `RedactedLoggingInterceptor` solo escribe método y ruta, sin la consulta.

## 6. Tests / Gates

- Unit: `SearchViewModelTest` (espera, cancelación y sugerencias que se quedan aunque estén en los resultados), `SearchFiltersViewModelsTest` (conteo con espera, aplicar, limpiar, sin conteo con texto, 1000+, borrar vistos y buscador de favoritos).
- Data: `PlacesIntegrationTest` con MockWebServer (las cuatro rutas; el conteo sin `orden`, `cursor` ni `limite`).
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: pendiente (`docs/pruebas-telefono.md` #68): buscar «caf» en Tula.

## 7. Plan de entrega

Un PR: "feat(nv-84): búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-04): implementada; compuertas locales y contrato contra staging; faltan el teléfono y la revisión de Osmar (D-84a, D-84b y D-84c).
