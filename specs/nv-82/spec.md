# NV-82 — Vaca: mis deudas y editar o borrar gastos

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 28_Vaca (deudas), `Vaca · *` y 45_AgregarGasto. Rama `feat/nv-82-vaca-deudas-gastos`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario vea lo que debe y le deben en todos sus grupos y corrija un gasto mal capturado.

## 2. Alcance / No-alcance

### Lo que se vio

La app agrega gastos y marca pagos, pero no usa `GET /vaca/mis-deudas` ni `PATCH`/`DELETE /gastos/{id}`.

### Historias y criterios de aceptación

- [ ] Desde Perfil o 44_MisGrupos, «Mis cuentas» muestra `debo` y `me_deben` con totales.
- [ ] Quien capturó un gasto (o el organizador) lo edita en 45_AgregarGasto con `If-Match`.
- [ ] Borrar pide confirmación; si ya hay deudas pagadas, la API pide `confirmar` y la app lo explica.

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

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`MyDebtsDto` en `feature/vaca`. Sin Room.

## 5. Seguridad y privacidad

Solo quien capturó o el organizador editan; la app oculta la acción a los demás.

## 6. Tests / Gates

- Unit: ViewModel de deudas, editar (409) y borrar con confirmación.
- Data: `VacaRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: grupo de QA A y B.

## 7. Plan de entrega

Un PR: "feat(nv-82): vaca: mis deudas y editar o borrar gastos". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
