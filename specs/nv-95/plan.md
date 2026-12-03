# plan.md — NV-95 — CI del PR en paralelo

> Deriva de `specs/nv-95/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `.github/workflows/ci-pr.yml`: disparadores, `concurrency`, jobs `changes`, `guardrails`, `build`, `lint`, `unit`, `ui`, `semgrep`, `gates` y `mast`.
- `.github/actions/preparar-android/action.yml`: JDK 17, android-36 y `setup-gradle` con caché de solo lectura fuera de `main`.
- `scripts/ci/cambios.sh`: ¿el PR toca código?
- `.github/dependabot.yml`: también la acción local.
- `AGENTS.md` §1, `.claude/skills/09-ci-matrix/SKILL.md`, `Memoria.md`.

## 2. Guardarraíles
- El check requerido se sigue llamando `gates (constitución §8)`; el ruleset no se toca.
- Acciones fijadas por SHA; `permissions: contents: read`.
- Ninguna compuerta bloqueante pasa a advisory.

## 3. Pruebas
- Las de la sección 6 de la spec.

## 4. Secuencia
1. Spec.
2. Workflow, acción local y `cambios.sh`.
3. Documentación.
4. Compuertas locales, PR y medición.

## 5. Verificación
- `actionlint` (Docker `rhysd/actionlint:1.7.7`), `yaml.safe_load`, `scripts/check_specs.sh`, `scripts/check_sdd.sh`, `scripts/critic-guardrails.sh`; CI del PR en verde.
