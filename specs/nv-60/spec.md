# NV-60 — Campo de hora sin «:» y «Cerrar un horario» con 422

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-30 con la cuenta Prueba QA. Rama `fix/nv-60-campo-hora`. Toca `nv-34` (alta), `nv-35` (49_NegReservas) y `nv-37` (54_NegCrear).

## 1. Objetivo

Que la hora (`HH:MM`) se pueda escribir en cualquier teléfono. Hoy los campos de hora abren el teclado numérico, y el de Samsung no trae «:», así que no hay forma de escribir una hora válida.

## 2. Alcance / No-alcance

### Lo que se vio

En 49_NegReservas → «Cerrar un horario», los campos «Desde» y «Hasta» piden `HH:MM` con el teclado numérico; en el Samsung ese teclado solo tiene dígitos, «.», «-» y «,». «Cerrar horario» nunca se habilita.

### Historias y criterios de aceptación

- [x] Un solo campo de hora compartido, `TimeField` (`feature/business/ui/TimeField.kt`): se escriben solo dígitos y la app muestra los dos puntos («1800» se ve «18:00»). El valor que recibe la pantalla sigue en `HH:MM`, así que la validación (`isValidTime`) y la API no cambian.
- [x] Los dos puntos se dibujan con una `VisualTransformation`: no forman parte de lo editable, así que el cursor no salta ni cambia el orden de los dígitos.
- [x] Pegar «18:00» también funciona (se ignora todo lo que no sea dígito); más de 4 dígitos se cortan.
- [x] Se usa en los tres lugares con hora: «Cerrar un horario» (49_NegReservas), horas del cupón (54_NegCrear) y horario de cada día en el alta (nv-34).
- [x] «Cerrar un horario» manda `desde` y `hasta` en RFC 3339 con segundos (`2026-12-01T12:00:00-06:00`). `OffsetDateTime.toString()` omite «:00» cuando los segundos son cero y la API (Go, `datetime=2006-01-02T15:04:05Z07:00`) respondía 422; la prueba de datos fijaba el formato sin segundos y por eso no lo detectó.
- [x] Si la API rechaza el bloqueo, el aviso sale dentro de la hoja (`BlockForm.error`); antes iba al aviso de la pantalla, tapado por la hoja, y no se veía nada.

### No-alcance

- Un selector de hora de reloj (`TimePicker`): no está en la maqueta; se puede proponer a Jorge aparte.
- Horas como «9:30» con un solo dígito de hora: hay que escribir «0930», igual que hoy pide `HH:MM`.

### Estados

Sin estados nuevos.

## 3. Contratos (API y navegación)

Sin cambios.

## 4. Modelo de datos

Sin cambios: las pantallas siguen guardando `HH:MM`.

## 5. Seguridad y privacidad

Sin cambios.

## 6. Tests / Gates

- Unit/UI (Robolectric): `TimeFieldTest`: los dígitos se vuelven `HH:MM`, y escribir «1800» y «0930» en el campo deja «18:00» y «09:30». `BusinessReservationsViewModelTest`: el error del bloqueo queda en la hoja y se borra al editar.
- Data: `BusinessHomeRepositoryImplTest` exige `desde` y `hasta` con segundos.
- Siguen verdes las pruebas del alta, de las reservas y del cupón.
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono: en «Cerrar un horario», escribir las horas con el teclado numérico del Samsung y que «Cerrar horario» se habilite.

## 7. Plan de entrega

Un PR: "fix(nv-60): campo de hora sin «:» en el teclado numérico". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-30): en el Samsung contra staging, «1800» se ve «18:00» y «Cerrar horario» responde 201 (antes 422). Pendiente de Osmar.
