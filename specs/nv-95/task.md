# NV-95 — CI del PR en paralelo

> Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec escrita (falta la firma del revisor y de la excepción D-95b)
- [x] 2. Una corrida por PR y `concurrency` por PR
- [x] 3. Jobs paralelos y agregador `gates (constitución §8)`
- [x] 4. Caché de Gradle de solo lectura en PR
- [x] 5. Solo documentos: jobs pesados omitidos y `gates` en verde
- [x] 6. MobSF solo en `main` y a mano
- [x] 7. `AGENTS.md`, skill `09-ci-matrix`, `Memoria.md` y Dependabot
- [ ] 8. Duración medida en el CI del PR

## T2 — Pruebas
- [x] Unit: `scripts/ci/cambios.sh` probado a mano (documentos, código, sin rutas, sin salto final).
- [x] Integración: Data sin cambios; siguen en los jobs `unit` y `ui`.
- [x] Seguridad: Security sin cambios; actionlint con shellcheck y `yaml.safe_load` limpios.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
