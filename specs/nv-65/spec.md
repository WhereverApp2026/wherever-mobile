# NV-65 — Mi ubicación en el mapa de Explorar

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G del 2026-11-30: en 32_ExpMapa no se ve dónde está el usuario. Rama `feat/nv-65-ubicacion-mapa`. Toca `nv-21` (32_ExpMapa, Figma `292:5280`).

## 1. Objetivo

Que 32_ExpMapa muestre dónde está el usuario y le deje volver a su ubicación, como la maqueta.

## 2. Alcance / No-alcance

### Lo que se vio

La maqueta (Figma `292:5280`) tiene un punto azul con halo en la ubicación del usuario y un botón de navegación arriba a la derecha. La app usaba la ubicación solo para centrar el mapa al abrirlo: sin punto ni botón.

### Historias y criterios de aceptación

- [x] Con permiso de ubicación, el mapa dibuja mi ubicación como en la maqueta: halo, anillo claro y centro del color principal, encima de los pines; tocarlo no hace nada.
- [x] Botón «Volver a mi ubicación» (`CircleIconButton` con `ic_wh_navigation`), debajo de los filtros a la derecha: lleva el mapa de vuelta a mi ubicación con el acercamiento inicial.
- [x] Sin permiso o sin señal no hay punto ni botón; el mapa sigue centrado en el respaldo, como antes.
- [x] La ubicación solo vive en el estado de la pantalla: no se guarda ni se manda sola a la API (igual que antes).

### No-alcance

- Seguir la ubicación en vivo mientras el usuario camina (lo hace 18_Navegando, que espera D25).
- Pedir el permiso desde el botón: si no hay permiso, el botón no aparece.
- 13_Mapa y 14_MapaFull de un plan (`PlanRouteMap`): se revisan aparte.

### Estados

Sin estados nuevos de pantalla; el punto y el botón dependen de `here`.

## 3. Contratos (API y navegación)

Sin cambios.

## 4. Modelo de datos

`ExploreMapUiState.here` y `recenter` (UI). Sin Room.

## 5. Seguridad y privacidad

La ubicación no se guarda ni se registra; solo se dibuja (constitución §6).

## 6. Tests / Gates

- Unit: `ExploreMapViewModelTest`: sin permiso no hay ubicación y centrar no hace nada; con permiso guarda mi ubicación y centrar la vuelve a pedir.
- Data: sin cambios de contrato; repositorios del mapa verdes.
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono: abrir 32_ExpMapa con permiso, ver el punto, mover el mapa y volver con el botón.

## 7. Plan de entrega

Un PR: "feat(nv-65): mi ubicación en el mapa de Explorar". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Borre, 2026-11-30), pendiente de Osmar.
