# NV-82 — Vaca: mis deudas y editar o borrar gastos

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 28_Vaca (deudas), `Vaca · *` y 45_AgregarGasto. Rama `feat/nv-82-vaca-deudas-gastos`. **Implementada el 2026-12-04.**

## 1. Objetivo

Que el usuario vea lo que debe y le deben en todos sus grupos y corrija un gasto mal capturado.

## 2. Alcance / No-alcance

### Lo que se vio

La app agrega gastos y marca pagos, pero no usa `GET /vaca/mis-deudas` ni `PATCH`/`DELETE /gastos/{id}`.

### Historias y criterios de aceptación

- [x] Desde 44_MisGrupos, «Mis cuentas» muestra `debo` y `me_deben` con totales, pendientes o pagadas; cada deuda abre la vaca de su grupo. (Perfil queda fuera: una sola entrada, junto a los grupos.)
- [x] Quien capturó un gasto (o el organizador) lo edita en 45_AgregarGasto con `If-Match`; a los demás la fila no se puede tocar.
- [x] Borrar pide confirmación; si ya hay deudas pagadas, la API pide `confirmar` y la app lo explica antes de repetir.

### No-alcance

- Mover dinero: la Vaca solo calcula (inventario §5).

### Estados

Sin deudas, conflicto de versión (409), requiere confirmar y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/vaca/mis-deudas?estado=`.
- `PATCH /api/v1/gastos/{id}` e `If-Match`.
- `DELETE /api/v1/gastos/{id}?confirmar=` e `If-Match`.

Fuente: `docs/endpoints.md` del backend; copiadas en `docs/routes.md` («Contrato de mis deudas y editar o borrar gastos»). Navegación: `MyDebtsRoute` y `AddExpenseRoute(id, mode, expenseId)`.

Visto en staging (2026-12-04): la lista de gastos trae `creado_por` y `version`; en partes iguales `montos_personalizados` llega `null` (la app lo acepta); versión vieja = 409 «el gasto cambió…».

## 4. Modelo de datos

`MyDebtsDto` en `feature/vaca`. Sin Room.

## 5. Seguridad y privacidad

Solo quien capturó o el organizador editan; la app oculta la acción a los demás.

## 6. Tests / Gates

- Unit: ViewModel de deudas, editar (409) y borrar con confirmación.
- Data: `VacaRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: grupo de QA A y B.

Archivos reales:

- Unit: `VacaViewModelsTest` (quién edita, editar con versión, 409 de versión, confirmar por deudas pagadas, borrar, gasto que ya no existe, mis cuentas y sin red).
- Data: `VacaRepositoryImplTest` (mis deudas, `If-Match`, `confirmar`, `montos_personalizados: null`).
- Capturas en `ScreenshotTest`: `45_editar_gasto`, `mis_cuentas`, `mis_cuentas_vacia` y `44_mis_grupos` (nueva tarjeta).
- Teléfono: ver `docs/pruebas-telefono.md` #65.

## 7. Plan de entrega

Un PR: "feat(nv-82): vaca: mis deudas y editar o borrar gastos". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-04): implementada; compuertas locales y contrato contra staging; falta la revisión de Osmar.
