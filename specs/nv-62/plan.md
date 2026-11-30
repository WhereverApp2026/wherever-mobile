# plan.md — NV-62 — Anticipo de la agenda

> Deriva de `specs/nv-62/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/data/BusinessHomeApi.kt`: `ReservationDto.deposit` como `AgendaDepositDto`.
- `feature/business/data/BusinessHomeRepositoryImpl.kt`: `deposit.cents` al dominio.

## 2. Guardarraíles
- Los DTO se escriben contra el `json:` del backend, no contra lo que la pantalla necesita.

## 3. Pruebas
- `BusinessHomeRepositoryImplTest` y `BusinessClientsSecurityTest` con el JSON real.

## 4. Secuencia
1. Spec.
2. DTO y mapeo.
3. Pruebas.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
