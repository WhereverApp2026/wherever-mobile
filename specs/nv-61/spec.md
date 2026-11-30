# NV-61 — Primera configuración de reservas de un negocio aprobado

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-30 con la cuenta Prueba QA. Rama `fix/nv-61-primera-config-reservas`. Toca `nv-37` (55_NegHoras) y `nv-38` (58_NegPerfil).

## 1. Objetivo

Que el dueño de un negocio recién aprobado pueda configurar y activar sus reservaciones desde la app. Hoy no puede: sin `reservas_config` no hay camino.

## 2. Alcance / No-alcance

### Lo que se vio

Con «Cafe Prueba QA» aprobado, en Negocio la fila «Recibir reservaciones» sale sin interruptor, y «Horas y cupo» solo dice «Tu negocio aún no tiene reservaciones configuradas» sin dejar guardar. La disponibilidad pública del negocio sale vacía (`"horarios": []`), así que nadie puede reservar.

### Causa

- `GET /negocios/mios` no trae `reservas_config` hasta el primer `PUT /negocios/{id}/reservas-config`, y ese `PUT` exige los tres campos: `acepta_reservas`, `capacidad_por_horario` (1 a 500) y `duracion_turno_min` (15 a 240) (`internal/negocios/panel/dto.go`).
- `BusinessCouponsRepositoryImpl.capacity()` respondía `NotFound` sin configuración, y 55_NegHoras mostraba solo el aviso (D-37e). 58_NegPerfil no dibujaba el interruptor si `acepta_reservas` venía vacío.

### Historias y criterios de aceptación

- [x] 55_NegHoras sin configuración: carga con `configured = false`, propone cupo 10 y turno de 60 min (se pueden cambiar) y muestra «Aún no recibes reservaciones… al guardar, tus reservaciones quedan activas».
- [x] El primer guardado manda `acepta_reservas: true` con cupo y turno (D-61a) y avisa «Listo, ya recibes reservaciones».
- [x] El `PUT` exige la configuración completa (`ReservasConfigRequest`): la primera vez también van `anticipo` fijo de 0, `politica_cancelacion` flexible, `confirmacion` automática y `permite_cambios` (D-61b). Sin ellos respondía 422 «Datos inválidos».
- [x] Si ya hay configuración, guardar el cupo conserva `acepta_reservas` tal como está: si el dueño las apagó, no se encienden.
- [x] 58_NegPerfil: sin configuración, la fila «Recibir reservaciones» muestra «Configurar», que lleva a 55_NegHoras; con configuración, el interruptor de siempre.
- [x] Si el negocio no aparece en `GET /negocios/mios`, sigue siendo `NotFound` con su aviso.

### Decisiones

- **D-61a — el primer guardado activa las reservas.** Decisión del usuario (2026-11-30). Porqué: quien configura cupo y turno por primera vez lo hace para recibir reservas; un paso menos. Se pueden apagar con el interruptor.
- **D-61b — valores neutros para lo que 55 no edita.** Anticipo fijo de $0, política flexible, confirmación automática y cambios permitidos (los mismos de la prueba de nv-37). Porqué: el `PUT` los exige, la maqueta de 55 no los tiene y son los que no cobran ni bloquean al cliente. Solo llenan lo que falta: lo ya guardado se conserva.

### No-alcance

- Configurar anticipo, política de cancelación o confirmación: no están en la maqueta de 55; el `PUT` conserva lo que haya.

### Estados

Nuevo: «primera configuración» en 55_NegHoras (aviso y valores propuestos).

## 3. Contratos (API y navegación)

Sin rutas nuevas. `PUT /negocios/{id}/reservas-config` con `{acepta_reservas, capacidad_por_horario, duracion_turno_min, …}` e `If-Match` (nv-37).

## 4. Modelo de datos

`CapacityConfig.configured` (dominio). Sin Room.

## 5. Seguridad y privacidad

Sin cambios.

## 6. Tests / Gates

- Unit: `CouponsAndCapacityViewModelsTest`: primera configuración propone valores, guarda y avisa.
- Data: `BusinessCouponsRepositoryImplTest`: sin `reservas_config` el primer `PUT` lleva `acepta_reservas: true` con cupo y turno; con las reservas apagadas, guardar el cupo no las enciende; negocio fuera de `mios` = `NotFound`.
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono: con «Cafe Prueba QA», «Configurar» → guardar → la disponibilidad pública trae horarios y otra cuenta puede reservar.

## 7. Plan de entrega

Un PR: "fix(nv-61): primera configuración de reservas de un negocio aprobado". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-30): en el Samsung, «Configurar» → guardar → `reservas-config` 200 y la disponibilidad pública pasó de `[]` a turnos de 8:00 con 10 lugares; Borre reservó. Pendiente de Osmar.
