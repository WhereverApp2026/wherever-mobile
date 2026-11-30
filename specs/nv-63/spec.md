# NV-63 — Panel de negocio con varios negocios

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-30: con nv-59, la cuenta ve sus dos negocios aprobados («Cafe Prueba QA» y «Restaurante Cafe Madero»). Rama `fix/nv-63-panel-varios-negocios`. Toca `nv-35` (48_NegPanel).

## 1. Objetivo

Que 48_NegPanel funcione con más de un negocio: el selector se ve completo y el Panel muestra siempre el negocio elegido.

## 2. Alcance / No-alcance

### Lo que se vio

- El selector (un chip por negocio) era una fila fija: el nombre largo del primero dejaba al segundo en una columna angosta, con el texto letra por letra; el chip crecía hacia abajo y empujaba el Panel fuera de la pantalla.
- El chip elegido era «Cafe Prueba QA» y el encabezado decía «Restaurante Cafe Madero»: `BusinessPanelViewModel.load()` no cancelaba la carga anterior y dejaba el Panel del negocio anterior mientras cargaba el nuevo.

### Historias y criterios de aceptación

- [x] El selector se desplaza a lo ancho; cada chip conserva su ancho y su texto en una línea.
- [x] Al elegir un negocio, la fila se mueve hasta su chip (`LazyRow` con `animateScrollToItem`): en el teléfono, con «Restaurante Cafe Madero» elegido, su chip quedaba fuera de la pantalla.
- [x] Al elegir otro negocio, el Panel se limpia (cargando) y la carga anterior se cancela: una respuesta vieja no pisa la nueva.
- [x] Con un solo negocio no hay selector, como antes.

### No-alcance

- Cambiar el selector por un menú desplegable: no está en la maqueta.

### Estados

Sin estados nuevos.

## 3. Contratos (API y navegación)

Sin cambios.

## 4. Modelo de datos

Sin cambios.

## 5. Seguridad y privacidad

Sin cambios.

## 6. Tests / Gates

- Unit: `BusinessPanelViewModelTest`: con el negocio anterior más lento, el Panel queda con el nuevo (falla sin el arreglo).
- Data: sin cambios de contrato; `BusinessHomeRepositoryImplTest` verde.
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- UI: captura de Roborazzi `48_neg_panel_dos_negocios` (claro, oscuro, chica con letra grande).
- Prueba en teléfono: cambiar entre los dos negocios y ver el Panel de cada uno.

## 7. Plan de entrega

Un PR: "fix(nv-63): Panel de negocio con varios negocios". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-30): en el Samsung, el selector se ve completo y el Panel cambia bien entre «Cafe Prueba QA» y «Restaurante Cafe Madero». Pendiente de Osmar.
