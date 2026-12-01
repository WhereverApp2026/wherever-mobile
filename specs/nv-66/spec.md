# NV-66 — Anticipo por persona en Horas y cupo

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-30: no se pueden probar las cuatro variantes `NegCheckin · *` con anticipo porque ninguna pantalla deja pedirlo. Rama `feat/nv-66-anticipo-horas`, desde `main` (#101 ya integrado por #107). Toca `nv-37` (55_NegHoras).

## 1. Objetivo

Que el dueño de un negocio aprobado pueda pedir un anticipo por persona al reservar y cambiarlo.

## 2. Alcance / No-alcance

### Lo que se vio

- En Figma el anticipo solo está en `45_NegOper` (paso 4 del alta): «Pedir anticipo al reservar» (interruptor, «Cubre lugares que no se presentan») y «Anticipo por persona» con − y +. Ni `55_NegHoras` ni `58_NegPerfil` lo tienen.
- La API solo lo guarda en `PUT /negocios/{id}/reservas-config`, y ese `PUT` solo acepta negocios `aprobado` o `pausado` (`internal/negocios/panel/service.go`): en el alta (`borrador`) no se puede guardar. Por eso nv-34 no lo dibujó en 45.
- Resultado: hoy todo negocio queda con anticipo fijo de $0 (nv-61, D-61b), y 50_NegCheckin nunca muestra «Anticipo cobrado» ni «Anticipo por cobrar».

### Historias y criterios de aceptación

- [x] 55_NegHoras muestra una tarjeta «Pedir anticipo al reservar» con su interruptor, como la de 45_NegOper.
- [x] Al encenderlo aparece «Anticipo por persona» con − y +, en pasos de $10; empieza en $30 (el valor de la maqueta) y no baja de $10.
- [x] Guardar manda `anticipo: {tipo: por_persona, valor}` en pesos (D-66c); apagado manda `{tipo: fijo, valor: 0}`. Cupo, turno y lo demás no cambian.
- [x] Cambiar solo el anticipo habilita «Guardar cambios».
- [x] Al cargar, si `reservas_config.anticipo` es `por_persona` con valor, la tarjeta sale encendida con ese monto.
- [x] Si los cobros del negocio no están activos, la API responde 422 `cobros_no_activos`: se avisa «Para pedir anticipo, primero activa tus cobros en «Cobros y pasarela de pago».» y no se pierde lo escrito.

### Decisiones

- **D-66a — el anticipo se edita en 55_NegHoras.** Decisión del usuario (2026-11-30). Porqué: es parte de la misma configuración de reservas que ya guarda 55 (`reservas-config`), y la única pantalla de Figma que lo tiene (45) es del alta, donde la API no lo acepta. Se sale de la maqueta: anotado para Jorge en `docs/revision-jorge.md`.
- **D-66b — solo por persona.** Como en 45_NegOper. La API también acepta `fijo` y `porcentaje`, pero ninguna pantalla los pide. Pasos de $10 desde $10 hasta $100,000 (tope propio; la API acepta más). Un anticipo fijo o en porcentaje guardado por otro medio se ve apagado y se reemplaza al guardar.
- **D-66c — `valor` en pesos.** La app maneja el anticipo en centavos, como todo el dinero, pero la API guarda el anticipo fijo y por persona en pesos: `CalcularAnticipo` (`internal/reservas`) multiplica `valor × 100`. La primera prueba en teléfono (2026-12-01) mandó 3000 pensando en centavos y la reserva de Borre para 2 pidió $6,000; ahora se manda `centavos / 100` y se lee `valor × 100`.

### No-alcance

- `mesas` y `max_personas` (backend nv-88): los acepta el mismo `PUT`, pero 45_NegOper no se guarda después del alta y 55 no los tiene en la maqueta. Otro slice.
- Política de cancelación y confirmación manual: siguen con D-61b.

### Limitación conocida

`GET /negocios/mios` no devuelve `reservas_config` (wherever-backend#164). Tras reabrir la app, 55 no sabe qué anticipo hay guardado: la tarjeta sale apagada y guardar el cupo lo apagaría. Cuando el backend lo devuelva, la app ya lo lee (criterio 5) sin cambios.

### Estados

Nuevo: tarjeta de anticipo apagada / encendida con monto; aviso de cobros no activos.

## 3. Contratos (API y navegación)

Sin rutas nuevas. `PUT /negocios/{id}/reservas-config` con `If-Match` y `anticipo{tipo: fijo|porcentaje|por_persona, valor}` (fijo y por persona en **pesos**, `0..10000000`: `CalcularAnticipo` multiplica `valor × 100`, y `× personas` en por persona). Valor > 0 sin cobros activos → 422 con campo `anticipo` y mensaje `cobros_no_activos`.

## 4. Modelo de datos

`CapacityConfig.depositPerPerson` (centavos, 0 = sin anticipo). Sin Room.

## 5. Seguridad y privacidad

Sin datos nuevos del usuario. El monto no se registra en logs.

## 6. Tests / Gates

- Unit: `CouponsAndCapacityViewModelsTest`: encender el anticipo propone $30, los pasos son de $10 y no baja de $10; cambiar solo el anticipo habilita guardar; `cobros_no_activos` muestra su aviso.
- Data: `BusinessCouponsRepositoryImplTest`: con anticipo manda `por_persona` en pesos; sin anticipo manda `fijo` 0; lee `por_persona` de `reservas_config`.
- Capturas: `55_neg_horas_anticipo` (encendido).
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono (hecha 2026-12-01, `docs/pruebas-telefono.md` #44): con «Cafe Prueba QA», $30 guardado; reserva de Borre para 2 con anticipo de $60; el dueño ve «Pago pendiente · Anticipo por cobrar $60» (`NegCheckin · Familia Ortega`). «Anticipo cobrado» necesita el pago en la app (35_Pasarela), fuera de este slice.

## 7. Plan de entrega

Un PR contra `main`: "feat(nv-66): anticipo por persona en Horas y cupo". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-01): compuertas locales y prueba en teléfono; falta la firma de Osmar.
