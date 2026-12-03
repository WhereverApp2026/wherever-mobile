---
name: 09-ci-matrix
description: Orden de CI-PR
---
# 09-ci-matrix

> Rector: `.specify/memory/constitution.md`. Ante conflicto, manda la constitución.

## What I do
- deps → build → lint → unit → data → security → ui → critic → routes → sdd → coverage → delta-check → mutation → semgrep → deps-scan.
- Desde `specs/nv-95`: ese orden se respeta dentro de cada job paralelo y en el reporte del job `gates (constitución §8)`, que es el check requerido y depende (`needs`) de todos. Un job nuevo se agrega a `needs` y al reporte de `gates`.

## Cuando usarme
Editar `ci-pr.yml`.

## No hacer
- Salirse de la constitución o añadir pantallas del producto en `nv-00…nv-03`.

## Verify
YAML válido con `yaml.safe_load`; actionlint limpio; orden respetado; `gates` sigue con ese nombre y en `needs` están todos los jobs bloqueantes.
