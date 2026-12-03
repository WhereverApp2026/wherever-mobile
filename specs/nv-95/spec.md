# NV-95 — CI del PR en paralelo (~5–7 min)

> Rector: `.specify/memory/constitution.md` (§8 orden CI-PR). Plantilla: `.specify/templates/spec-template.md`. Base: `specs/nv-39` (compuertas del PR).
> **Origen: pedido de Osmar (2026-12-02).** Cada PR esperaba ~16–21 min el check requerido `gates (constitución §8)`, y con la regla «rama al día» había que correrlo dos veces. Rama `ci/nv-95-ci-rapido`. Sin cambios en la app.

## 1. Objetivo

Que el check `gates (constitución §8)` de un PR termine en ~5–7 min sin quitar ninguna compuerta de la constitución §8, para no depender de ramas de integración solo por el tiempo de la CI.

## 2. Alcance / No-alcance

### Lo que se vio (corrida verde 46999513388)

- Un solo job `gates` con todo en serie: lint 216 s, ui · data instrumentada 206 s, build 186 s, unit · data · security 135 s, coverage 36 s, semgrep 14 s, deps 12 s, sbom 8 s, más preparación y emulador. Aparte, `mast (MobSF, advisory)` 294 s después de `gates`.
- `on: push` sin filtro y `on: pull_request`: dos corridas por cada push a una rama con PR, peleándose los runners. La `concurrency` por `github.ref` no las juntaba (`refs/heads/…` contra `refs/pull/N/merge`).
- Un cambio solo de documentos (spec, `Memoria.md`) pagaba los ~18 min completos.

### Historias y criterios de aceptación

- [x] Una sola corrida por push: `pull_request` para las ramas, `push` solo a `main` y `workflow_dispatch` (D-95a).
- [x] `concurrency` por PR (`ci-pr-<número>`) con `cancel-in-progress` en PR; en `main` cada push termina (D-95a).
- [x] Las compuertas corren en jobs paralelos: `guardrails` (gitleaks, critic, routes, strings, specs, sdd), `build` (deps, build, APK, deps-scan, release firmado, sbom), `lint` (ktlint, detekt, Android Lint), `unit` (unit, data, security, coverage, delta-check), `ui` (instrumentada en emulador) y `semgrep` (propias y registro) (D-95b).
- [x] Un job final con el nombre exacto `gates (constitución §8)` depende de todos (`needs`, `if: always()`), escribe la tabla de resultados en el orden de §8 y falla si alguno falló, se canceló o no corrió. El ruleset de `main` no cambia.
- [x] Caché de Gradle con `gradle/actions/setup-gradle`: solo `main` la escribe, los PR la leen (D-95c). La caché de build de Gradle (`org.gradle.caching=true`) ya estaba activa y viaja en esa caché.
- [x] Cambio solo de documentos: `scripts/ci/cambios.sh` decide; los jobs pesados quedan `skipped`, `guardrails` corre igual y `gates` pasa en verde (D-95d).
- [x] `mast (MobSF, advisory)` solo en `push` a `main` y a mano; ya no compite con los PR (D-95e).
- [x] Ninguna compuerta se quitó ni pasó a advisory: las bloqueantes siguen bloqueantes y `delta-check` sigue advisory.

### Excepción al orden de §8 (D-95b)

La constitución §8 da el orden `deps → build → lint → unit → data → security → ui → critic → routes → sdd → coverage → delta-check → mutation → semgrep → deps-scan`. Desde nv-95 ese orden se respeta **dentro de cada job** y en el **reporte** de `gates`, pero los jobs corren a la vez: `lint` no espera a que termine `build`, ni `critic` a `ui`. Porqué: el orden servía para fallar pronto en una sola máquina; en paralelo cada compuerta falla tan pronto como antes o antes, y el PR solo se fusiona si **todas** pasan, que es lo que la constitución protege. Ninguna compuerta usa el resultado de otra salvo `deps-scan` (lee `deps.txt` de `deps`) y `coverage`/`delta-check` (leen las pruebas de `unit`), y esas siguen en el mismo job y en orden. Excepción pendiente de firma de Osmar; si se aprueba, se propone ajustar la redacción de §8 («orden de reporte; los jobs pueden correr en paralelo»).

### No-alcance

- Cambiar el ruleset de `main` o el nombre del check requerido.
- `codeql.yml` (ya corre aparte y solo en PR a `main`).
- Configuration cache de Gradle: los plugins (ktlint, detekt, kover, cyclonedx) no están probados con ella; queda para otra spec si hace falta.
- Mutación (Pitest): sigue sin configurar (`specs/nv-39` §2.6).

### Depende de

Nada de la app ni del backend.

## 3. Contratos (API y navegación)

Sin cambios de API ni de navegación. Contrato de la CI:

| Job | Nombre del check | Corre en solo documentos | Bloquea |
|---|---|---|---|
| `changes` | `changes` | sí | sí (si falla, `gates` falla) |
| `guardrails` | `security · critic · routes · sdd` | sí | sí |
| `build` | `deps · build · deps-scan · sbom` | no | sí |
| `lint` | `lint` | no | sí |
| `unit` | `unit · data · security · coverage` | no | sí (`delta-check` advisory) |
| `ui` | `ui · data instrumentada` | no | sí |
| `semgrep` | `semgrep` | no | sí |
| `gates` | `gates (constitución §8)` | sí | **check requerido** |
| `mast` | `mast (MobSF, advisory)` | solo `main` / a mano | no |

### Decisiones

- **D-95a.** Disparadores `pull_request` + `push: branches: [main]` + `workflow_dispatch`, `concurrency` `ci-pr-${{ github.event.pull_request.number || github.ref }}` y `cancel-in-progress` solo en PR. Porqué: el `push` a cualquier rama duplicaba cada corrida; en `main` no se cancela para que cada merge deje su caché y su APK.
- **D-95b.** Jobs paralelos con un job agregador `gates`. Porqué: el ruleset exige el check `gates (constitución §8)`; un agregador con `needs` + `if: always()` mantiene ese nombre y no deja pasar un job fallido, cancelado o saltado sin razón.
- **D-95c.** `setup-gradle` con `cache-read-only` fuera de `main`, en la acción local `.github/actions/preparar-android` (JDK 17, android-36, Gradle) que usan los cuatro jobs con Gradle. Porqué: un PR que escribe caché expulsa la de `main` del límite de 10 GB, y la caché de `main` es la que todos los PR leen.
- **D-95d.** `scripts/ci/cambios.sh` (como el del backend): solo `docs/`, `specs/`, `.specify/`, `.claude/` y `*.md` cuentan como documentos; `.github/`, `scripts/`, `.semgrep/`, `gradle/`, `app/` y cualquier otra ruta son código. Ante la duda (sin rutas), corre todo. En `push` a `main` y a mano siempre corre todo. Porqué: una spec o `Memoria.md` no cambian el APK, y las compuertas de texto (critic, specs, sdd, gitleaks) siguen corriendo.
- **D-95e.** MobSF solo en `main` y a mano. Porqué: es advisory (`continue-on-error`), no bloquea ningún PR y ocupaba un runner ~5 min por corrida. La constitución §6 pide MAST, no que corra en cada PR; en `main` sigue revisando cada APK que entra.

## 4. Modelo de datos

Sin cambios.

## 5. Seguridad y privacidad

- Las compuertas de seguridad no cambian: gitleaks sobre toda la historia, Semgrep propio y del registro, OSV, Android Lint (Security), detekt, CodeQL y las pruebas Security siguen bloqueantes.
- Permisos del workflow: `contents: read`. Los secretos del keystore solo los ve el paso de release del job `build`, como antes.
- Ninguna expresión `${{ github.event.* }}` entra a un `run:`: el evento llega por `env`.
- La acción local no agrega acciones de terceros; las que usa siguen fijadas por SHA. Dependabot revisa también `.github/actions/preparar-android`.

## 6. Tests / Gates

- Unit: sin pruebas nuevas de la app (no cambia código Kotlin). `scripts/ci/cambios.sh` se probó a mano: solo documentos → `false`; con `app/`, `.github/`, `build.gradle.kts` o sin rutas → `true`; la última línea sin salto de línea también cuenta.
- Data: sin cambios; `testDebugUnitTest` (Data con MockWebServer) y `connectedDebugAndroidTest` siguen en los jobs `unit` y `ui`.
- Security: gitleaks, Semgrep, OSV y Android Lint siguen bloqueantes; `actionlint` 1.7.7 (con shellcheck) y `yaml.safe_load` sin hallazgos sobre los workflows y la acción local.
- CI del propio PR: `gates (constitución §8)` en verde y duración medida (sección 7).

## 7. Plan de entrega

1. Spec, `scripts/ci/cambios.sh`, acción local y `ci-pr.yml` en paralelo.
2. `AGENTS.md` (CI), skill `09-ci-matrix`, `Memoria.md` y Dependabot.
3. `scripts/check_specs.sh`, `scripts/check_sdd.sh`, `scripts/critic-guardrails.sh` y actionlint.
4. PR contra `main` con la duración medida del CI. Sin fusionar.

### Medición

- Antes (run 46999513388): `gates` ~16–21 min en serie, más `mast` ~5 min.
- Después: ver la descripción del PR y `Memoria.md` (nv-95).

## Aprobación

- [ ] Revisor: Osmar — fecha:
- [ ] Excepción al orden de §8 (D-95b) firmada por Osmar.
