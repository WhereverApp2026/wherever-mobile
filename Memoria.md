# Memoria — Wherever Móvil

> Constitución §10. Por fase o slice: estado, decisiones con porqué, errores a evitar. Máx 10000 líneas. Sin datos sensibles.

## Fase nv-00 — Estructura SDD (2026-10-28)
- Estado: estructura SDD creada (`.specify/memory/constitution.md` canónico + espejo raíz + templates + specs `nv-00…nv-03` + docs vivos + `.Claude Code` con 5 sub-agentes y skills). **Tareas sin ejecutar.**
- Decisión: canónico en `.specify/memory` (estándar Spec Kit) + espejo en raíz. Porqué: compatibilidad con herramientas y visibilidad.
- Decisión: Kotlin + Compose + MVVM, Room como fuente de verdad. Porqué: requisito del proyecto móvil y modo sin conexión.
- Decisión: tokens con Keystore, solo HTTPS. Porqué: seguridad y privacidad desde el día 1.
- Decisión: etapa recortada a arquitectura base. Porqué: pedido del docente; las pantallas llegan con `nv-04+`.
- Deuda: Crashlytics/analítica, publicación en Google Play, firma automática, MobSF, rendimiento (Macrobenchmark) y mutación como gate.
- A evitar: token falso, repositorio simulado en pruebas de datos, `Dispatchers.IO` fijo, `fallbackToDestructiveMigration`, workaround sin issue, pantallas de negocio en `nv-00…nv-03`.

## Arquitectura, proyecto Gradle y specs de producto (2026-11-04)
- Estado: `specs/nv-04`, proyecto Gradle con pantalla `home`, `specs/nv-05`, specs `nv-06…nv-38` y `specs/README.md`. Revisados los 162 frames de `maqueta/figma-frames/`; un script comprobó que cada uno cae en una spec. Verificado: `assembleDebug` y `ktlintCheck` pasan. Sin correr: `lintDebug`, pruebas ni la app en emulador. En esta fase las tareas de `nv-01` aún no se ejecutaban.
- Decisión: `specs/NNN-nombre` para arquitectura y producto, además de `nv-00…nv-03`. Porqué: formato de Spec Kit pedido en el encargo. Choca con constitución §11 (`/specs/nv-0X`): pendiente enmendar o renombrar (D21). Resuelta el 2026-11-05: ver la fase de esa fecha.
- Decisión: `AuthHeader` e `Authenticator` separados, aunque el encargo pedía un solo interceptor. Porqué: manda constitución §4.
- Decisión: el refresh con lock único y cliente aparte. Porqué: la API rota el refresh, y reusar uno viejo cierra todas las sesiones.
- Decisión: `datastore` y `core-splashscreen` como excepción de stack. Porqué: los piden US-013 y US-001 (`specs/nv-04 §5.1`).
- Decisión: versiones estables más recientes a esta fecha, en `gradle/libs.versions.toml`. AGP 9.5 trae Kotlin integrado (sin plugin `kotlin-android`) y exige Gradle ≥ 9.6.
- Límite: detekt 1.23.8 (último estable) no corre sobre JDK 25, el único JDK local (JBR de Android Studio). La 2.0 sigue en alfa. Falla con el mensaje `25.0.4`. Correr `detekt` con JDK 17-22. **Falta abrir su issue** (constitución §2.6).
- Entorno: `JAVA_HOME` no está definido en el equipo; apuntarlo al JBR de Android Studio para usar `gradlew`.
- Entorno: AGP 9.5 usa Build-Tools 36.0.0 por defecto y lo descarga solo si faltan, aunque esté instalado el 37.
- Decisión: `app/build.gradle.kts` declara solo lo que el código usa (Compose, Navigation, Hilt); el catálogo conserva las versiones del stack. Porqué: WorkManager agregaba al manifiesto `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` y `FOREGROUND_SERVICE` sin usarse.
- A recordar: al agregar WorkManager, registrar esos permisos en `docs/permissions-matrix.md`.
- A evitar: escribir `sdk.dir` con barras invertidas sin escapar: da `Invalid file path`. Usar barras normales.
- A evitar: tratar la maqueta como contrato. Contradice a la API en varios puntos que afectan al Sprint 1 (D01-D08 en `specs/README.md`).
- A evitar: inventar endpoints. Lo que no está publicado queda como "Pendiente de backend", en forma de necesidades, no de contratos.

## Pantallas del Sprint 1 conectadas a la API (2026-11-04)
- Estado: base (red, tokens, Room) y pantallas de Bienvenida, Login, Registro, Recuperar, Revisa tu correo, Gustos, Perfil, Editar perfil, Ajustes, Sesiones, Privacidad, Eliminar cuenta y Eliminación pendiente. Verificado: `assembleDebug`, `testDebugUnitTest` (103), `ktlintCheck` y `lintDebug` sin hallazgos. Prueba en dispositivo: ver la sección siguiente.
- Decisión: se implementan pantallas del producto, aunque la etapa `nv-00…nv-03` las excluye. Porqué: encargo explícito del usuario. `nv-01` queda ejecutada en parte, sin `debug/conexion` ni scripts; `nv-02` y `nv-03` siguen pendientes.
- Decisión: la UI muestra el `mensaje` de la API, por encargo. Excepciones: 423 en login y 409 en perfil, con texto propio.
- Decisión: sin `BaseRepository`, `BaseViewModel` ni `PageResult` (`nv-02`). Porqué: nada los usa todavía, y la regla es sin código muerto.
- Decisión: los repositorios usan DAO falso en las pruebas JVM y MockWebServer real. Porqué: Room necesita Android y Robolectric está fuera del stack. La prueba con Room real está en `androidTest`. Es una desviación de constitución §2.7 mientras no corra en emulador.
- A evitar: el shell altera las barras invertidas de `local.properties`: `sdk.dir` lleva `C\:/Users/...`.
- A evitar: `mipmap-anydpi` no resuelve el ícono adaptable; usar `mipmap/` con `minSdk` 26.
- A evitar: sin `tools:locale="es"` en `strings.xml`, lint revisa la ortografía en inglés.

## Prueba en teléfono contra staging (2026-11-04)
- Estado: flujo completo probado en un Samsung SM-A346M (Android 16): Bienvenida, Registro, Gustos, Inicio, Perfil, Editar perfil, Ajustes, Sesiones, Privacidad, cerrar sesión, Login, Recuperar y Eliminar cuenta. Verificado: `assembleDebug`, `testDebugUnitTest` (105), `ktlintCheck` y `lintDebug`. Sin correr: emulador (no hay imagen instalada), `connectedDebugAndroidTest` y `detekt`.
- Corregido: texto negro en tema oscuro fuera de un `Surface` (`LocalContentColor` en `WhereverTheme`), aviso de correo ilegible, barra de estado que ignoraba el tema de la app, pestaña activa poco visible, "Cafes" en Mis gustos, y título e íconos de la Bienvenida.
- Decisión: instalar como `com.wherever.mobile.qa` con un init script de Gradle fuera del repo. Porqué: el teléfono tenía otra build de `com.wherever.mobile` con otra firma, y reemplazarla exigía desinstalarla.
- Decisión: no corregir el tema intermitente (D40) ni las fuentes en Xiaomi (D41). Porqué: no hay causa confirmada.
- A evitar: scripts de `adb` con toques por coordenadas sin comprobar antes la pantalla y el bloqueo. Con pantalla bloqueada, los toques y el texto caen donde no toca.
- A evitar: credenciales reales en `adb shell input text`: `adbd` las deja en logcat. Solo cuentas de prueba, y limpiar logcat al terminar.
- A recordar: en Xiaomi/HyperOS, `input tap` exige activar "Depuración USB (ajustes de seguridad)".
- A recordar: `python -I` ignora `PYTHONIOENCODING`; en Windows hay que reconfigurar `stdout` para imprimir emojis.

## Preparación para ejecutar en este equipo (2026-11-05)
- Estado: rama `spec/arquitectura`; `local.properties` con `API_BASE_URL=https://18-227-230-50.sslip.io/api/v1/`; sin ejecutar build ni app (pedido del usuario).
- Decisión: usar `compileSdk`/`targetSdk` 36 porque este equipo no tiene Android SDK 37 y el canal estable no lo ofrece; bajar `coreKtx` a 1.18.0, `navigation` a 2.9.5, `lifecycle` a 2.10.0, `hilt-lifecycle-viewmodel-compose` a 1.3.0, el BOM de Compose a 2026.03.00 (Compose 1.10.5) y OkHttp a 5.4.0 porque sus versiones nuevas exigen `compileSdk 37` o AGP 9.1.
- Decisión: usar AGP 9.0.1 porque el Android Studio instalado (AI-253) rechaza 9.5.0; se conserva Gradle 9.8.2 y Kotlin 2.4.21, que KGP requiere por su variante `gradle96`.
- Decisión: `@OptIn(ExperimentalTextApi::class)` en `Type.kt` porque Compose 1.10.5 aún marca `FontVariation` como experimental; en 1.12 ya era estable.
- A evitar: subir esas dependencias hasta instalar API 37; Gradle fallará por `minCompileSdk`.

## Specs con las tres suites obligatorias (2026-11-05)
- Estado: las 35 specs de producto (`nv-04`…`nv-38`) declaran en su §6 las suites **Unit**, **Data** y **Security** (antes solo 3 las tenían completas). Plantilla `.specify/templates/spec-template.md`, `AGENTS.md §4` y nuevo `scripts/check_specs.sh` actualizados. Verificado: `SPECS-OK (35 specs)`, y `SPECS-FAIL` con una spec temporal sin las suites.
- Decisión: la suite de integración se llama `Data` porque así la nombra la constitución §7 (Room en memoria + MockWebServer) y la cadena de CI; el alias "integración" vive en el comentario de la plantilla.
- Decisión: `check_specs.sh` revisa solo `specs/NNN-*` (7 secciones + Aprobación + las 3 suites). `specs/nv-*` usan otra plantilla y los cubre `check_sdd.sh`.
- A evitar: publicar una spec sin las tres suites: la puerta devuelve `SPECS-FAIL`.

## CI/CD y puertas SDD (2026-11-05)
- Estado: la rama ya tiene todos los gates ejecutables y verificados en local: `critic-guardrails` → PASS, `check_routes` → OK, `check_strings` → OK, `check_specs` → SPECS-OK (36 specs), `check_sdd` → SDD-OK. Nuevos: `scripts/check_routes.sh`, `check_strings.sh`, `check_sdd.sh`, `critic-guardrails.sh`, `check_coverage.sh`, `check_delta_coverage.py`, `.semgrep/semgrep.yaml`, `.github/workflows/ci-pr.yml` (21 pasos, validado con `yaml.safe_load`) y `specs/nv-39`.
- Decisión: un solo paso para las cuatro suites de la constitución §7 (`testDebugUnitTest`): viven en el mismo source set y separarlas repetiría el task sin ganar señal.
- Decisión: `critic-guardrails.sh` aplica el patrón de credenciales solo fuera de `app/src/test` y `app/src/androidTest` (un `TEST_PASSWORD` de fixture no es secreto), y las claves reales (`AIza`, `ghp_`, `AKIA`, llaves privadas) sí se buscan en todo el repo.
- Decisión: `.semgrep/semgrep.yaml` con dos reglas propias en 0 hallazgos (`fallbackToDestructiveMigration`, `http://` en `app/src/main/java`); el registry corre advisory hasta afinar baseline. `AGENTS.md §5` registra ahora `compileSdk 36` (lo exige `check_sdd.sh`).
- Decisión: mutación (Pitest) y Dependency-Check quedan **fuera** del workflow: no están en `libs.versions.toml` y añadirlos exige acuerdo (constitución §3). No se simulan para no dar verde falso.
- A evitar: los scripts en Git sin bit de ejecución → al commitear usar `git add --chmod=+x scripts/*.sh` (y `scripts/check_delta_coverage.py` no necesita bit).
- Pendiente (primer rojo previsible): cobertura medida **28,16 %** (1104/3920) frente al umbral ≥ 45 % → el paso `coverage` fallará hasta subir pruebas; `lint { warningsAsErrors = true }` no se ejecutó en local. Hace falta push a GitHub para ver el workflow en Actions. **Resuelto 2026-11-06:** las pruebas nuevas + exclusión de Composables → `coverage` en verde.
- D21 resuelta el 2026-11-05 (sección siguiente).

## Correcciones del equipo: CI/CD, estructura y pruebas por spec (2026-11-05, noche)
- Estado: rama `spec/arquitectura` con el trabajo de Diego (`spec/035-ci-cd`, por fast-forward). Specs renombradas a `nv-04…nv-39`, cada una con `spec.md`, `plan.md`, `task.md` y `checklists/gates.md`. CI con gitleaks, OSV, Kover 45 %, emulador y APK. Verificado: `assembleDebug`, `ktlintCheck`, `detekt` (JDK 17), `lintDebug`, `testDebugUnitTest` (147, con 9 reglas Konsist en `ArchitectureTest`), acciones fijadas por SHA, `koverVerifyDebug`, `assembleDebugAndroidTest` y todos los scripts de puerta. Sin correr: `connectedDebugAndroidTest` (no hay dispositivo) ni el primer run en Actions. Resumen y pendientes en `docs/revision-jorge.md`. Sin aprobaciones firmadas.
- Decisión: D21 → `specs/NNN-nombre` pasa a `specs/nv-(NNN+4)`. Porqué: constitución §11 y `main`, donde `nv-04` ya es arquitectura. Choca con el `nv-05` de `main` (auth de Diego): resolver al fusionar.
- Decisión: `check_specs.sh` revisa `nv-04+` con `spec-template.md` (y exige plan, task, gates y revisor); `check_sdd.sh` deja la forma Contexto/Requisitos solo para `nv-00…nv-03`. Porqué: conviven dos formas de spec y la plantilla canónica es la de 7 secciones.
- Decisión: las pruebas de integración leen las respuestas de `docs/contexto_api_sprint1.md` (`testing/ApiDoc.kt`). Porqué: "respuestas exactas" sin copiar JSON a mano; si cambia el contrato, cambian las pruebas.
- Decisión: Kover excluye código generado y funciones `@Composable`/`@Preview`: 71,99 %, contra 37,17 % sin esa exclusión. Porqué: Kover mide solo JVM y la UI va en Compose Testing. **A revisar por Jorge.**
- Decisión: deps-scan con OSV (`scripts/check_deps_osv.py`) y no con el plugin Dependency-Check. Porqué: sin clave NVD, que sería un secreto en CI, y sin descargar la base completa en cada run.
- Decisión: gitleaks como binario verificado por checksum, no `gitleaks-action`. Porqué: en organizaciones la acción pide una licencia como secreto.
- Decisión: Room real en `androidTest` contra MockWebServer por HTTPS local (`okhttp-tls`). Porqué: `network_security_config` prohíbe el cleartext también en el dispositivo; no se relaja la config de la app.
- A evitar: el JWT de ejemplo de la doc trae `…` (U+2026); en una cabecera HTTP OkHttp lo rechaza y la petición no sale (prueba colgada en `takeRequest()`). Normalizar a `...` y poner `Timeout` en las pruebas con MockWebServer.
- A evitar: AGP 9.0.1 con JDK 25 falla en `compileDebugNavigationResources` ("Could not isolate value"). Usar JDK 17 para todo el build.
- A evitar: `gradle/gradle-daemon-jvm.properties` (lo genera Android Studio, sin versionar) fuerza el daemon a JDK 25; apartarlo para correr detekt con JDK 17.
- A evitar: heredocs con comillas simples en el shell de la herramienta y escapes `
` dentro de Python embebido; escribir el script a un archivo.
- A recordar: la imagen `android-37.0` del SDK de este equipo está vacía y no hay `sdkmanager`; para pruebas instrumentadas hace falta instalar una imagen desde Android Studio o conectar un teléfono.
- A recordar: el DNS del equipo falla a ratos (`Host desconocido`); reintentar Gradle antes de tocar nada.

## CI en verde de punta a punta (2026-11-06)
- Estado: corrida #5 de `eaf3fdb` → **success en 7 min 42 s**, los 23 pasos (lint, unit/data/security, gitleaks, KVM + emulador, critic/routes/strings/specs/sdd, coverage 45 %, delta, semgrep, OSV, APK). La suite UI por fin corrió: el runner da `/dev/kvm` porque el repo pasó a **público**. Sin corridas pendientes.
- Estado: `spec/arquitectura` (7 commits de Jorge: specs `nv-XX`, gitleaks/OSV, `fix(calidad)` con JDK 17, 6 suites nuevas, `docs/revision-jorge.md`) bajado a `spec/035-ci-cd` en `eaf3fdb`. Conflictos resueltos: `ci-pr.yml` (su 23 pasos + `emulator-boot-timeout: 900`), `AuthHeaderInterceptor`, `ProfileScreen` y `detekt.yml` (su lado, ya validado en su corrida), y un `@Suppress("SpreadOperator")` duplicado en `UiText.kt` que dejó el merge (habría sido error de compilación).
- Decisión: `UiText.asString` conserva un solo `@Suppress("SpreadOperator")`. Porqué: apilar dos `@Suppress` sobre la misma declaración no es repeatable en Kotlin.
- Decisión: el aviso de credenciales del commit público queda anulado; se confirmó con la usuaria. La URL de staging en `gradle.properties` queda visible con el repo público.
- A evitar: leer un log viejo de Actions y corregir código que ya está corregido; antes de diagnosticar, mirar el SHA de la corrida (`f89d225` frente a `43cfedf` costó un ciclo de ida y vuelta).
- A evitar: timeout del emulador con 900 s = sin aceleración; sin `/dev/kvm` el paso `ui` nunca pasa en el runner estándar de un repo privado.
- Pendiente: el PR #3 (`spec/035-ci-cd`) tiene base `main` y sale `mergeable: dirty` (27 commits, 304 archivos); cambiar la base a `spec/arquitectura` o decidir cómo se retoma `main` (ver sección siguiente).

## ArchitectureTest portado de main, en verde (2026-11-06)
- Estado: el run #11 del PR #3 fallaba en `testDebugUnitTest` por 2 reglas de `arch/ArchitectureTest` (portado en `9efafd2` sin correrlo en local). Corregido; 144 pruebas JVM verdes, cobertura 71,97 %.
- Decisión: `core/database` queda fuera de la regla de capas y tiene la suya: solo puede importar `*Entity`/`*Dao` de `feature/*/data`. Porqué: `WhereverDatabase` debe listar las entidades de cada feature (Room lo exige; nv-04 lo pide así).
- Decisión: `Dispatchers.IO` vive en `core/common/DefaultDispatcherProvider.kt`; `AppModule` solo lo instancia. Porqué: es la convención que la regla espera y deja un único sitio que nombra el despachador.
- A evitar: portar reglas de Konsist de otra rama sin correr `testDebugUnitTest` antes del push; los paquetes y nombres de archivo no son los mismos.

## Specs firmadas (2026-11-06)
- Estado: Jorge firmó como revisor las 40 specs (`nv-00…nv-39`) en `spec/035-ci-cd`: línea de revisor en `spec.md`, `task.md` y `checklists/gates.md`, y **Estado** pasado a aprobada. Las casillas "CHECKLIST_PR.md OK" y "Sin conflicto con constitución" de cada spec siguen sin marcar: son comprobaciones aparte.

## API en CloudFront y cotejo con el backend (2026-11-08)
- Estado: rama `feat/api-cloudfront` desde `spec/035-ci-cd`, con URL `https://d302bvc0018nfp.cloudfront.net/api/v1/`. Verificado: `ktlintCheck`, `detekt`, `lintDebug`, `testDebugUnitTest` (144), `koverVerifyDebug` (71,97 %), `assembleDebug` y puertas de scripts. Sin verificar: `/health`, `/ready`, `/ping`, login y flujo real (503, backend apagado por horario; sin dispositivo). CI sin ver: GitHub da 404 sin sesión. Detalle en `docs/revision-jorge.md`.
- Decisión: se conserva la nota de apagado 22:00/08:00 y se añade el 503 en HTML. Porqué: nv-12 §11 del backend y su Terraform mantienen el horario.
- Decisión: US-232/233 quedan "Pendiente de backend", sin pantallas. Porqué: ninguna rama de `wherever-backend` (`main` = `f79917e`) tiene rutas de amigos.
- Decisión: no se implementa `datos_sensibles` en esta rama. Porqué: requiere spec y UI de consentimiento (US-010/US-022).
- Pendiente: Gustos con alergias dará 422 contra el backend actual. **Resuelto 2026-11-12 en nv-43** (consentimiento de datos sensibles).
- A evitar: leer un 503 de CloudFront como fallo de la app; fuera de horario el balanceador responde HTML.
- A recordar: `git add` del `gradle.properties` local arrastra `org.gradle.tooling.parallel`, que no es parte de ningún cambio; preparar solo la línea que toca.

## Integración a main (2026-11-09)
- Estado: `main` = `c56da67`, con `spec/arquitectura`, `spec/035-ci-cd` (PR #3) y `feat/api-cloudfront` (PR #13). CI de `main` en verde. Etiqueta de respaldo: `respaldo-main-2026-11-09`. Pendientes en `docs/revision-jorge.md`.
- Decisión: un solo `ArchitectureTest`, en `arch/`, y `Dispatchers` permitido solo en `DefaultDispatcherProvider`. Porqué: la regla de `spec/arquitectura` (solo `core/di`) chocaba con `d3aa814`.
- Decisión: paso de CI que borra SDK sin uso antes del emulador. Porqué: faltaban 30 MB para `userdata`; libera unos 14 GB y no toca las pruebas.
- A evitar: diagnosticar "Timeout waiting for emulator to boot" como KVM sin leer el `FATAL` del emulador al inicio del paso.
- A evitar: tocar una regla de arquitectura sin correrla con el código de la rama destino.
- A recordar: los 504 al descargar (Gradle, GitHub Releases) se relanzan sin cambiar código; primero se lee el log, porque un fallo en el paso gitleaks puede ser solo la descarga.
- A recordar: `gh` está en `C:\Program Files\GitHub CLI` y puede no estar en el `PATH` de la herramienta. El repo es privado, y `/dev/kvm` siguió disponible en el runner.

## Identificador y build de release (2026-11-11)
- Estado: rama `chore/application-id`, `specs/nv-41`. `applicationId`/`namespace` = `com.wherever.mobile` confirmados (sin cambios); firma de release por `WHEREVER_KEYSTORE_PATH`/`_PASSWORD`/`WHEREVER_KEY_ALIAS`/`WHEREVER_KEY_PASSWORD`. Verificado con JDK 17: `ktlintCheck`, `detekt`, `lintDebug`, `testDebugUnitTest` (158), `koverVerifyDebug`, `assembleDebug`, scripts de puerta, `assembleRelease` sin variables (APK sin firmar) y con keystore de prueba (`apksigner verify` OK). Sin verificar: APK de release en teléfono contra staging (sin dispositivo).
- Decisión: sin variables de firma, `assembleRelease` sale sin firmar en vez de fallar. Porqué: CI y otros equipos compilan release sin el keystore.
- Riesgo: R8 de AGP 9.0.1 avisa "error occurred when parsing kotlin metadata" con Kotlin 2.4.21. No rompe el build; probar login y perfil con el APK de release antes de publicar.
- A recordar: el JDK 17 descargado no trae `keytool`; usar el de `Android Studio/jbr/bin`.
- Estado (2026-11-12): `main` (nv-40, PR #15) integrado en `chore/application-id` sin conflictos. Puertas otra vez en verde con JDK 17, en tres partes: (1) `assembleDebug ktlintCheck detekt lintDebug`; (2) `testDebugUnitTest koverVerify` con 173 pruebas y 0 fallos; (3) scripts de puerta (critic PASS, SDD-OK, SPECS-OK con 38 specs, routes OK, strings OK, cobertura 73,08 %) y `assembleRelease` con APK sin firmar.
- A evitar: correr todas las puertas en una sola invocación de Gradle en este equipo, porque Claude Code la mata por falta de memoria. Correrlas por partes con `--max-workers=2`, y `assembleRelease` con `--no-daemon --max-workers=1`.
- Estado (2026-11-12): nv-41 integrado en `main` por el PR #16 (`3dbe85d`, merge manual de Jorge). La CI de `main` (corrida 43178363977) está en verde. Pendiente: probar el APK de release en un teléfono contra staging, sobre todo login y perfil, por el aviso de R8.
- A recordar: el modo automático bloquea `gh pr merge` sin revisión, así que el merge lo hace Jorge desde GitHub.

## Fecha de nacimiento sin fechas futuras (2026-11-12)
- Estado: rama `fix/fecha-nacimiento`, `specs/nv-42`. El calendario de Registro solo deja escoger entre hoy hace 100 años y hoy (`SelectableDates`) y abre en hace 18 años. `validateBirthDate` da tres mensajes: fecha futura, demasiado vieja y menor de edad. Verificado con JDK 17, una compuerta por vez: ktlint, detekt, lint, 190 pruebas, cobertura 73,32 %, `assembleDebug`, `assembleRelease` y `assembleDebugAndroidTest`. La prueba de UI pasó en la CI del PR #17. Contra staging (12:15): fecha futura → 422 en `fecha_nacimiento`; `/health`, `/ready`, `/ping` → 200; login con correo inexistente → 401.
- Decisión: "hoy" sale del `Clock` inyectado en la zona del teléfono y se pasa a medianoche UTC para el calendario (`BirthDateBounds`). Porqué: Material 3 representa cada día como medianoche UTC, y comparar con la hora UTC actual dejaría escoger mañana de noche en México.
- Decisión: el límite de 100 años es solo de la app. Porqué: la doc de la API pide 18+ y AAAA-MM-DD, nada más.
- Decisión: Compose Testing (`ui-test-junit4`, `ui-test-manifest`) entra en `androidTest`. Porqué: ya estaba en el catálogo y en el stack (constitución §3), pero no se usaba.
- A evitar: `LocalDate.EPOCH` y otras APIs de `java.time` que llegaron en API 34; con minSdk 26, lint las marca `NewApi` y la app se cae en teléfonos viejos. Usar `LocalDate.ofEpochDay(0)`.
- A recordar: en las pruebas de UI, un día del `DatePicker` se busca por su descripción (esqueleto `yMMMMEEEEd` en UTC y el idioma del dispositivo), no por el número del día, que la librería oculta de la semántica.

## Consentimiento de datos sensibles (2026-11-12)
- Estado: rama `fix/datos-sensibles` (sale de `fix/fecha-nacimiento`, PR #17), `specs/nv-43`. Gustos pide una casilla de consentimiento expreso al escribir alergias y manda `PATCH privacidad {datos_sensibles: true}` antes de `PUT gustos`. Privacidad tiene el interruptor "Datos sensibles"; si hay alergias guardadas, retirarlo pide confirmación. Room pasa a la versión 2 con `MIGRATION_1_2`. Verificado con JDK 17, una compuerta por vez: ktlint, detekt, lint, 205 pruebas, cobertura 74,23 %, `assembleDebug`, `assembleDebugAndroidTest`, `assembleRelease`, scripts y Semgrep. Sin verificar: `MigrationTest` en emulador (corre en CI) y el guardado real contra staging.
- Decisión (Jorge): casilla en Gustos más interruptor en Privacidad. Porqué: las alergias son un dato de salud, y la LFPDPPP pide consentimiento expreso para datos sensibles; deducirlo del chip de Alergias no lo es.
- Decisión: el `PATCH` de privacidad solo se manda si hay alergias y el perfil no tenía el permiso, y su fallo corta el guardado. Porqué: sin el permiso, el `PUT` de gustos daría 422; y así reintentar no repite el `PATCH`.
- A evitar: `addMigrations(*arreglo)`, porque detekt marca `SpreadOperator`. Pasar cada migración por nombre.
- A recordar: un campo nuevo en una entidad de Room necesita `@ColumnInfo(defaultValue = …)` igual al `DEFAULT` de la migración, o `runMigrationsAndValidate` falla al comparar esquemas.

## Presupuesto con barra y cantidad manual (2026-11-12)
- Estado: rama `feat/presupuesto-manual`, `specs/nv-44`. Gustos tiene la barra (libre, paso de $50 al soltar) y los campos Mínimo/Máximo sincronizados; `BudgetValidator` valida vacío, $0 a $50,000 y mínimo ≤ máximo; el 422 sale bajo su campo. Verificado con JDK 17, una compuerta por vez: ktlint, detekt, lint, 230 pruebas, cobertura 75,44 %, `assembleDebugAndroidTest`, `assembleRelease`, scripts y Semgrep. `BudgetSectionTest` 6/6 en el teléfono de Jorge.
- Decisión (Jorge, 2026-11-13): cada paso en su rama desde `main` actualizado y su PR; sin push directo a `main`, y el merge lo hace Jorge en GitHub. Revierte la idea del 2026-11-12 de trabajar directo en `main`.
- Decisión: lo escrito a mano no se redondea y una cantidad mayor de $1000 deja la barra al tope sin recortar lo escrito. Porqué: la barra solo es un atajo visual; la API acepta cualquier entero con max ≥ min.
- Decisión: tope de $50,000 solo en la app. Porqué: la API no lo pide; evita errores de dedo.
- A evitar: dejar una clase auxiliar (`BudgetActions`) en un archivo con otro nombre; detekt marca `MatchingDeclarationName`.
- A recordar: las pruebas instrumentadas pueden correr en el teléfono de Jorge por USB (`ANDROID_SERIAL`) en lugar del emulador, que consume mucha memoria en este equipo.

## Transiciones entre pantallas y pulido de UI (2026-11-13)
- Estado: rama `feat/transiciones-ui`, `specs/nv-45`. `core/designsystem/Motion.kt` concentra duraciones, curvas, transiciones del `NavHost`, `PhaseCrossfade`, `LoadingSwap` y `AnimatedFieldError`. `navigation/SafeNavigation.kt` guarda cada navegación. Fuentes estáticas por peso. Verificado con JDK 17, una compuerta por vez: ktlint, detekt, lint, 240 pruebas, cobertura 75,27 %, `assembleDebug`, `assembleDebugAndroidTest`, `assembleRelease`, scripts y Semgrep. Sin correr en local: las 8 pruebas de UI nuevas (van a la CI).
- Decisión: los toques navegan solo desde `RESUMED` (`navigateFrom`/`popFrom`), y los resultados de la API si la pantalla sigue arriba de la pila (`navigateOnResult`/`popOnResult`). Porqué: los eventos se recogen con `LaunchedEffect`, que sigue activo en segundo plano. Con la guarda de `RESUMED`, un login terminado con la app en segundo plano se perdía y la pantalla se quedaba atorada.
- Decisión: Sora y DM Sans como archivos estáticos por peso (fontTools, OFL). Porqué: en el teléfono, la fuente variable con `FontVariation` dibujaba todos los pesos en 400; se midió con una prueba instrumentada.
- A evitar: `togetherWith` en `AnimatedContent` cuando no debe cambiar de tamaño: trae `SizeTransform()` con resorte y deja el contenido anterior a la vista aunque la entrada y la salida sean `None`. Usar `ContentTransform(..., sizeTransform = null)`. Lo detectó la prueba de UI en la CI del PR #21.
- A evitar: `android:enableOnBackInvokedCallback` sin `tools:targetApi="33"`, porque lint marca `UnusedAttribute` con minSdk 26.
- A recordar: el teléfono de Jorge rechaza `input tap` de `adb` y, a veces, la instalación de la APK de pruebas (`INSTALL_FAILED_USER_RESTRICTED`); hay que aceptar en pantalla.
## Notificaciones push con Firebase (2026-11-14)
- Estado: rama `feat/notificaciones-push`, `specs/nv-46`. FCM con plugin google-services 4.6.0 y BoM 35.2.0. `PUT /dispositivos {token, plataforma}` tras login/registro, al arrancar con sesión y en `onNewToken`; `DELETE /dispositivos {token}` antes de logout y logout-todos. Tocar un push lee `data.tipo` y los ids (`PushDestination`); hoy todos abren Inicio porque Notificaciones, Votar y los perfiles de amigos aún no existen (`navigation/PushNavigation.kt`). Escrito sin SDK de Android: sin compilar en local; lo valida la CI del PR.
- Decisión: el plugin google-services solo se aplica si existe `app/google-services.json`. Porqué: el archivo no va en Git (constitución §6) y la CI no usa secretos; sin él la app compila sin push.
- Decisión: la baja del teléfono va antes de `auth/logout`. Porqué: el `DELETE` necesita el JWT, que el logout revoca.
- A evitar: valores por defecto en los DTO que deben viajar siempre; `ApiJson` no escribe defaults y el campo desaparece (pasó con `plataforma`).

## Autenticación en el teléfono (2026-11-18, tarde)
- Estado: rama `fix/auth-telefono` desde `main`, `specs/nv-49`, versión 2 (0.1.1). Reproducido en el teléfono de Jorge con logcat: login, registro, logout y recuperar llegan bien a la API; fallaban la presentación (campos y error ocultos en horizontal o con teclado) y un DNS momentáneo. El correo de recuperación no sale porque staging no tiene SMTP (backend).
- Decisión: `FormScreen` pasa el pie al scroll bajo 520 dp de alto, en vez de bloquear la rotación. Porqué: la app publicada ya gira y bloquearla es una regresión para quien la usa así.
- Decisión: `RetryingDns` reintenta una vez solo `UnknownHostException`. Porqué: la petición no salió, así que no duplica un `POST`.
- A evitar: escribir con `adb shell input` sin esperar: el teclado mueve el diseño y el texto cae en otro campo. Usar Tab (`keyevent 61`) entre campos y `uiautomator dump` con `MSYS_NO_PATHCONV=1` en Git Bash.
- A recordar: en MIUI `settings put system user_rotation` no gira la app; los casos de poca altura se prueban con `FormScreenCompactTest` o con el teclado abierto.
- A recordar: una build de depuración con `versionCode` mayor se reemplaza con `adb install -r -d`.
- A evitar: `scripts/check_coverage.sh` sin reporte previo lanza Gradle con el JDK del sistema y daemon; correr antes `koverVerifyDebug` con `gate.sh`.

## Inicio, Explorar y ficha del lugar (2026-11-18)
- Estado: rama `feat/inicio-recomendaciones`, `specs/nv-47`, `versionCode 2`. Inicio real (`/inicio`, clima, compañía, "Por qué", "No me interesa" con deshacer, eventos), ubicación aproximada en contexto, Explorar (búsqueda, filtros, recientes, vacío), ficha completa y favoritos. Verificado con JDK 17, una compuerta por vez: ktlint, detekt, lint, 272 pruebas, cobertura 74,18 %, `assembleDebug`, `assembleDebugAndroidTest`, `assembleRelease`, scripts y Semgrep. Staging responde 200 pero sin negocios: no se vio una ficha real.
- Decisión: medir el avance contra el backlog v3 (684 SP) en `docs/avance.md`; una historia cuenta si se usa de punta a punta, y las de solo servidor si ya están en `wherever-backend`. Porqué: el usuario pidió el % contra historias y SP.
- Decisión: PR apilados, cada uno con base `main` y sobre la rama anterior, como nv-43 sobre nv-42. Porqué: cada slice usa pantallas del anterior (Inicio abre la ficha) y los merges los hace Jorge después; además así `versionCode` sube sin conflictos.
- Decisión: tres repositorios de lugares (catálogo, reseñas y favoritos). Porqué: detekt `TooManyFunctions` y los siguientes slices (check-in, reseñas propias, favoritos de planes) los extienden por separado.
- Decisión: ubicación con `LocationManager` y solo `ACCESS_COARSE_LOCATION`. Porqué: Play Services está fuera del stack y la app no necesita la ubicación precisa.
- A evitar: Coil 3.6.3, porque exige `compileSdk 37`; se usa 3.3.0 con `coil-network-okhttp` (Coil 3 no trae red por defecto).
- A recordar: el JDK 17 está en el scratchpad de la sesión `ceb6bb66…/jdk17dl/jdk-17.0.20.1+1`; `gradle-daemon-jvm.properties` ya no existe en `gradle/`.

## Foto de perfil (2026-11-18, tarde)
- Estado: rama `feat/fotos-perfil` (worktree `../wherever-mobile-nv50`), `specs/nv-50`, versión 3. Galería y cámara probadas en el teléfono de Jorge contra staging.
- Decisión: Photo Picker y `TakePicture` sin pedir `CAMERA` ni `READ_MEDIA_IMAGES`. Porqué: el sistema da acceso solo a la foto elegida; pedir permisos de más es peor para la privacidad y para Play.
- Decisión: cliente OkHttp aparte (`@UploadClient`) para S3. Porqué: el formulario firmado no lleva token y el token no debe salir del dominio de la API.
- A evitar: probar fotos con la galería real del teléfono: hay fotos personales. Copiar una imagen de prueba con `adb push` a `Pictures/`.
- A evitar: `TaskStop` de una cadena de compuertas no mata el bucle `for` ni Gradle: quedan procesos `java` del JDK 17; cerrar esos PID uno por uno.
- A recordar: varias ramas a la vez con `git worktree`; solo una compila a la vez.

## Integración en main y cuenta (2026-11-19)
- Estado: a pedido de Jorge ("ve subiendo todo a main"), se integraron en `main` nv-46 (push), nv-49 (auth en el teléfono), nv-47 (Inicio), nv-50 (foto de perfil) y nv-48 (plan con IA); los PR #22, #24 y #25 se cerraron solos. Versiones: nv-47 → 3 (0.2.0), nv-50 → 4 (0.2.1), nv-48 → 5 (0.3.0), nv-51 → 6 (0.4.0).
- Estado: nv-51 (`feat/cuenta-seguridad`): cambiar contraseña y correo, Mis datos (exportar y borrar historial). 347 pruebas, ktlint, detekt, lint, cobertura y scripts en verde con JDK 17.
- Decisión (Jorge, 2026-11-19): push directo a `main`, cada cosa en cuanto pase sus compuertas. Revierte la del 2026-11-13 (PR y merge de Jorge). Porqué: el equipo esperaba los cambios.
- A evitar: confiar en `checklists/gates.md` de una rama WIP. nv-48 y nv-50 decían "compuertas en verde" y en la CI de `main` fallaron detekt (`MagicNumber`, `TooManyFunctions`, `LongParameterList`, `ReturnCount`) y lint (`UseKtx`, `Bitmap.scale`). Correr las compuertas antes de subir.
- A evitar: constantes que se llamen `*_PASSWORD = "..."`: `SourceSecurityTest` las toma por secreto.
- A evitar: el 401 de "contraseña incorrecta" en `PUT /auth/password` y `PUT /usuarios/yo/correo` pasa por el `Authenticator`: renueva, repite y el segundo 401 llega a la app sin cerrar la sesión. Tratarlo como error de campo, no como sesión vencida.
- A recordar: compilar desde cero tarda ~27 min en este equipo; trabajar en el worktree principal para aprovechar la compilación incremental (~4 min). Los daemons de Gradle de tareas detenidas quedan vivos: `./gradlew --stop`.

- Estado: nv-52 (`feat/notificaciones`): Avisos (lista por cursor, grupos Hoy/Semana/Antes, filtros, leídas, borrar), campana con no leídos en Inicio y horario silencioso en Ajustes. Push con destino inválido abre Avisos. 363 pruebas y todas las compuertas locales en verde.
- Bloqueo (para Jorge): gitleaks de la CI de `main` falla por `"key":"cuarentena/img1"` en `PhotoUploadIntegrationTest` (commit `9672d7c` de nv-50; regla `generic-api-key`, entropía 3,51). Es la ruta S3 de prueba, no un secreto, pero gitleaks revisa todo el historial: hace falta una excepción en `.gitleaks.toml` (como la del refresh de ejemplo). No la agregué: cambiar el escáner de secretos es decisión de Jorge. Mientras falle, la CI se salta ui, critic, rutas, specs, cobertura y Semgrep.
- A evitar: plurales sin `many` en español; lint (`MissingQuantity`) lo marca error.
- A evitar: `rm` de `app/build/generated/ksp` con Gradle vivo; Windows bloquea los archivos y KSP falla con `FileNotFoundException`. `./gradlew --stop` antes.

- Estado: nv-53 (`feat/amigos`): Amigos (pestañas, filtro, aceptar/rechazar/cancelar), Agregar amigos (usuario o teléfono, código, sugerencias, mi usuario y mi código), Perfil de la persona (agregar, eliminar, bloquear). Room 4 con `username`, `friendCode` y `priv_searchableByUser`. Push sociales abren `PersonRoute`. 379 pruebas y compuertas locales en verde.
- Decisión: el QR del código de amigo (US-234) queda fuera: no hay librería de QR ni cámara en el stack; el código se comparte como texto. Porqué: constitución §3, sin librerías fuera del stack sin acuerdo.
- A evitar: heredocs grandes con `python - <<'EOF'` en la herramienta Bash a veces fallan con "unexpected EOF"; escribir el script con Write y ejecutarlo.

- Estado (2026-11-19): se trabaja directo en `main`, sin ramas ni PR (pedido de Jorge). Métrica: pantallas que funcionan / 162 en `docs/avance.md`. CI de `main` otra vez en verde tras la excepción de gitleaks (`40e8ff7`). nv-54 (reservas sin pago) integrado.
- A evitar: `adb shell uiautomator dump /sdcard/...` desde Git Bash convierte la ruta; usar `MSYS_NO_PATHCONV=1`.
- A evitar: `connectedDebugAndroidTest` desinstala la app al terminar y borra la sesión del teléfono. Para una clase sola: `installDebug installDebugAndroidTest` y `adb shell am instrument -w -e class …`.
- A recordar: en el Xiaomi (MIUI) las pruebas de UI se cuelgan ("MIUILOG- Permission Denied Activity") hasta dar `adb shell appops set com.wherever.mobile 10021 allow` (ventanas en segundo plano); se pierde al reinstalar.
- Estado: Insignias (nv-14) con catálogo local; Registro probado en el teléfono contra staging (cuenta QA `@example.com`).
- Estado: nv-08 NuevaContrasena y enlaces de correo (`7f8866f`); nv-18 aviso dentro de la app (8 s), notificación privada en el bloqueo y Aceptar desde Avisos, probado con push real (cuenta QA B → cuenta del teléfono).
- A evitar: el login de staging limita a ~10 por minuto (429); en scripts de prueba guardar el token un rato. No bloquear el teléfono de Jorge con `keyevent 26`: tiene PIN y adb no lo desbloquea.
- A evitar: rutas con parámetros `token`/`password`: `SourceSecurityTest` lo prohíbe; guardar el token en memoria (`PendingEmailLink`).

- Pausa (2026-11-19, tarde): `main` = `7791a86`, CI verde. Búsqueda (nv-19) quedó en la rama `wip/pausa` con pruebas unitarias en verde y sin lint/release ni prueba de Personas en el teléfono. Dónde seguir: `docs/pendientes.md`.
- 2026-11-19 (noche): Búsqueda (nv-19) integrada en `main` desde `wip/pausa` con las 7 compuertas en verde (JDK 17, `--no-daemon --max-workers=1`). `docs/pendientes.md` reescrito como lista viva (% por área, prioridades, endpoints, bugs, ramas). A evitar: correr las 7 compuertas en una sola llamada de más de 10 min (se va a segundo plano); separar `assembleRelease`.

- 2026-11-19 (noche, 2): limpieza de GitHub. `wip/pausa` ya estaba en `main` (368f097); borradas `wip/pausa`, `feat/plan-ia`, `feat/fotos-perfil`, `feat/inicio-recomendaciones`, `fix/auth-telefono` (local y remoto, `git log main..` vacío) y sus worktrees. #24/#25 ya fusionados (comentados). #12 core-ktx 1.19.1 cerrado: exige compileSdk 37 + AGP 9.1. Después, con permiso de Jorge: Dependabot #5–#7 integrados (a333916), #8–#11 cerrados (compileSdk 37), todas las ramas salvo `main` borradas y 36 runs fallidos viejos de Actions eliminados. nv-55 en `main` (ed5c83f), CI verde.
- nv-55 (continuación): paleta oscura corregida (`RouteBlueLight`, `InkRaised`, `InkTrack`): el indicador de la barra inferior y la píldora del selector eran del mismo color que `surface`. `WhereverTextLink` sin relleno lateral. Bienvenida en horizontal sin ilustración si no cabe. Perfil: `consumeWindowInsets` (la barra del sistema se sumaba dos veces).
- A evitar: `colorScheme.primaryContainer`/`surfaceVariant` iguales a `surface` en oscuro; `RouteBlue` fijo en textos sobre superficies del tema. `FormScreen` dentro de un `Scaffold` con barra inferior necesita `consumeWindowInsets(padding)`.
- A evitar: detener con TaskStop un script que lanza `./gradlew` deja el daemon vivo y bloquea el siguiente build; usar `./gradlew --stop`.

- Pausa (2026-11-19, noche): Área 1 en curso. `main` = `8c306fc` (08_Permisos, nv-11). `wip/pausa` = `8f0004c` con 89_SinConexion (nv-16) sin compilar. Siguiente paso exacto en `docs/pendientes.md` ("⏸ Pausa"). Decisiones del área en `docs/revision-jorge.md`.
- A recordar: las compuertas se corren en un worktree aparte (`../wm-gates`) con `scratchpad/gates.sh <sha>` para seguir trabajando mientras tanto.
- A evitar: rutas con `/` en argumentos de scripts Python desde Git Bash: usar `MSYS_NO_PATHCONV=1`.

- Estado (2026-11-20): nv-16 Sin conexión, mantenimiento y versión mínima; previsualizaciones y capturas de NuevaContrasena, Ajustes, Privacidad y EliminarCuenta; Buscar Personas con Amigos/Solicitud enviada. Área 1 16/17 (Insignias bloqueada por backend), Descubrir 14/29 (resto bloqueado por backend o D25). 57/162 = 35,2 %.
- Decisión (2026-11-20): Reintentar de Sin conexión siempre intenta la llamada; el monitor de red (`core/common/ConnectivityMonitor`) solo informa a la UI. Por qué: la regla de nv-40 (`ConnectionSecurityTest`) prohíbe frenar peticiones con un chequeo previo de red, que en datos móviles daba falsos "sin conexión".
- Decisión (2026-11-20): `GET /personas/buscar` no trae la relación; la búsqueda la cruza con `amistades?estado=amigos|enviadas`. En Personas no se ofrece la IA.
- A evitar: `lintDebug` no corre en el ciclo rápido (ktlint/detekt/tests); fallos de lint (`InlinedApi`, `UseKtx`) y de Konsist aparecieron solo en las compuertas completas. Correr `lintDebug` y `testDebugUnitTest` completo antes de dar algo por listo.
- A evitar: `adb` no está en el PATH de Git Bash (`$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe`); un `| tail` escondió "command not found" y se reportó "sin teléfono" por error.
- A evitar: el interruptor apagado de Material usa `outline`/`surfaceContainerHighest` por defecto; con `OutlineSoft` no llegaba a 3:1. `ToggleRow` fija los colores de apagado.

- Estado (2026-11-20, tarde): equipo de tres. Jorge = Social, Planes, Reserva y lo compartido; Osmar = Modo negocio (nv-34 a nv-38); Diego = Recuerdos, Reseñas y Ayuda (nv-31 a nv-33). Specs listas con endpoints reales del backend, `CONTRIBUTING.md`, `docs/equipo/`, Issues por spec y `main` protegida (solo PR con CI verde). Decisiones en `docs/revision-jorge.md`.
- A recordar: el contrato de la API está en `wherever-backend/docs/endpoints.md` de `origin/main`; la copia local del backend puede ir atrasada (`git fetch` y `git show origin/main:docs/endpoints.md`).

- Estado (2026-11-20, noche): nv-17 feed de amigos en `feat/nv-17-feed` con compuertas verdes y PR a `main`. 61/162 = 37,7 %. Falta 29_PlanAmigo/14_MeApunto en teléfono (ningún momento de staging enlaza un plan).
- A evitar: en Xiaomi sin "Instalar vía USB" activo, `installDebug`/`connectedDebugAndroidTest` se quedan colgados o fallan con `INSTALL_FAILED_USER_RESTRICTED`; y detener un `connectedDebugAndroidTest` desinstala la app y el APK de pruebas. Instalar con `adb install -r` y correr con `adb shell am instrument -w -e class …`.
- A evitar: una tarjeta `clickable` fusiona la semántica de sus hijos; un `testTag` en un texto interno se busca con `useUnmergedTree = true` o `assertIsDisplayed` falla aunque esté en pantalla.
- A evitar: en el teléfono, tocar por coordenadas de una captura falla si la lista aún carga; sacar los límites con `uiautomator dump` justo antes del toque. Escribir credenciales con `adb input text` y pasar de campo con Tab (keyevent 61), nunca tocando el segundo campo con el teclado abierto.
- Estado (2026-11-20, noche): nv-20 27_AmigoOpc (Silenciar con `PUT /amistades/{id}/silencio`, Eliminar, Bloquear) en `feat/nv-20-amigo-opciones`, apilada sobre nv-17. 62/162 = 38,3 %. Silenciar probado contra staging y devuelto a apagado.
- A evitar: probar una `ModalBottomSheet` con `createComposeRule` en el Xiaomi deja la prueba colgada; se prueba el contenido aparte (`FriendOptionsContent`) y la hoja a mano en el teléfono.
- A evitar: `uiautomator dump` da `bounds=[0,0][0,0]` en etiquetas de la barra inferior (semántica fusionada); el helper `scratchpad/tap.sh` las salta.
- A recordar: desde la protección de `main`, también Jorge (y Claude) integra por PR; nada de push directo.

- Pausa (2026-11-20, tarde): `main` = `810b91e`. nv-17 (feed de amigos) en `wip/pausa`, compilado y con la suite unitaria verde, sin compuertas ni teléfono ni PR. Bug de `mapApiError` (códigos específicos → `Unknown`) corregido ahí con prueba. Siguiente paso exacto en `docs/pendientes.md` ("⏸ Pausa (2026-11-20, tarde)").
- A recordar: desde el 2026-11-20 todo va por PR a `main`, también el trabajo de Jorge.

- Estado (2026-11-21): 25_MiCodigo con ZXing (generar con `core`, leer con `zxing-android-embedded`); #34 cerrado, #35/#36/#37 en `main`. Pantallas 63/162. Pruebas que esperan el teléfono en `docs/pruebas-telefono.md`.
- A evitar: dejar que el lector de ZXing pida la cámara: si se niega muestra "la cámara ha encontrado un problema". Pedirla antes con `RequestPermission` y mostrar un aviso propio.
- A evitar: `printf | grep -q` con `set -o pipefail` en scripts: falla al azar con "Broken pipe". Usar `grep -q … <<<"$var"`.
- A recordar: QR en Compose con celdas de píxeles enteros (`floor`); con fracciones el antialias deja rayas.
- A recordar: staging se apaga 22:00–08:00; de noche solo se prueba el modo sin servidor.

- Estado (2026-11-21, mediodía): nv-25 44_MisGrupos y 45_GrupoChat en `feat/nv-25-grupos`. Compuertas locales en verde (ktlint, detekt, debug, androidTest compila, unitarias + capturas, lint, kover) y scripts (critic, sdd, specs, routes, strings). En el teléfono solo sin servidor (staging 503); no suman al % hasta probarlas con la API (`docs/pruebas-telefono.md` #9-#10).
- A evitar: correr `ScreenshotTest` con el JDK 17 descargado: falla con `Could not initialize class sun.awt.Win32FontManager`. detekt con JDK 17 y pruebas/capturas con el JBR de Android Studio.
- A recordar: revisar las capturas grabadas en claro y oscuro; así salieron los chips sin contraste en oscuro (`StatusPill` con tintes fijos necesita `contentColor = Ink`).

- Estado (2026-11-21, tarde): PR #40 (nv-25) integrado en `main` (`2c62246`). Rediseño Boceto 2 en `feat/boceto2-rediseno` (guía: `docs/diseno_boceto2.md`). Hecho: 1) tokens: 7 hex de §2.2, botones 52 dp, campo 14 y tarjeta 18 (`Radius.Field`/`Radius.Card`), Sora solo Bold, escala de §3 con espaciado 0; 2) logo nuevo (`docs/logo/logo-nuevo.jpg`) en el ícono adaptativo (fondo blanco, `drawable-nodpi/ic_launcher_logo.webp`) y en `LogoMark` (Login y Bienvenida, `logo_wherever.webp`). Falta: barra de 5 con "+" y hoja 15_Crear; "Continuar con Google"; campo de 52 dp de alto.
- Decisión: `labelLarge` queda en DM Sans Bold 14 (etiquetas de campo, enlaces, chips: su uso mayoritario) y los botones usan `ButtonText` (DM Sans Bold 17), en vez de subir `labelLarge` a 17 como sugiere §3. Así se iguala Figma sin agrandar 15 etiquetas.
- Decisión: el logo nuevo trae el nombre dentro; en Bienvenida sustituye a la fila "pin + Wherever" (el nombre queda como `contentDescription`). El ícono monocromo (Android 13+) y la pantalla de arranque siguen con el pin vectorial: el logo es una foto y no sirve como silueta.
- A evitar: grabar capturas con `-Proborazzi.test.record=true`: la tarea solo lee `-Proborazzi.record=true`. Con la otra, verifica, y con el umbral de 1 % un cambio de tipografía pasa sin grabar.

- Estado (2026-11-22): Boceto 2, pasos 3-5 en `feat/boceto2-rediseno`. Barra de 5 (`core/designsystem/BottomBar.kt`): Inicio, Explorar (brújula), "+" naranja, Planes y Perfil; el "+" abre la hoja 15_Crear (`CreateOption`). Navegan "Armar un plan con IA" (`CreatePlanRoute`) y "Planear con amigos" (`MyGroupsRoute`); las otras 3 dicen "Próximamente". "Continuar con Google" en Login y Registro (`GoogleSignInBlock`) avisa que llega pronto: la API no tiene Google. Campo de texto a 52 dp con `BasicTextField` + `DecorationBox`.
- A evitar: `fillMaxHeight()` dentro de `NavigationBar`: solo tiene alto mínimo y la barra se estira a toda la pantalla (salió así en el teléfono). Centrar con `align(Alignment.CenterVertically)`; lo cuida `BottomBarCreateTest`.
- A recordar: `OutlinedTextField` fija 56 dp de alto mínimo; para 52 hay que usar `BasicTextField` con `OutlinedTextFieldDefaults.DecorationBox` y relleno vertical de 14.
- A evitar: correr la suite de UI en el Xiaomi en horizontal: 4 pruebas fallan porque la pantalla queda baja. Fijar vertical (`settings put system accelerometer_rotation 0` y `user_rotation 0`) y devolver `accelerometer_rotation 1` al terminar.
- A evitar: instalar el APK de debug mientras otro Gradle reempaqueta (`assembleDebugAndroidTest` en paralelo): quedó sin `Hilt_WhereverApp` y la app se cerraba al abrir. Volver a generar con `assembleDebug` solo.
- Pendiente para Jorge: los enlaces de términos y aviso en Registro esperan 87_Ayuda (nv-33).
- Estado (2026-11-22, mañana): PR #44 integrado (`5b68152`). 10_Inicio de Figma en `feat/boceto2-inicio`: `HomeCover.kt` (portada, buscador con chispa IA) y `HomeCarousels.kt` (carrusel "Cerca de ti" 160 × 184, "Planes de tus amigos"); captura `10_inicio_*`; espacio en "¿No tienes cuenta? Crea una". Decisiones en `docs/revision-jorge.md`.
- A recordar: el MCP de Figma (plan Starter) tiene límite de llamadas; si se acaba, trabajar con la captura ya descargada y `docs/diseno_boceto2.md`.
- Estado (2026-11-21, noche): nv-33 86_Ayuda (Diego) en `feat/nv-33-help`: buscador sin acentos, 9 preguntas en acordeón, contacto y «Reportar un problema» con `POST /errores`; fila Ayuda en Ajustes. Compuertas locales en verde (ktlint, detekt, lint, 527 unitarias + capturas, kover 81,24 %, assembleDebug) y scripts. Sin probar contra staging (503 en fin de semana) ni en teléfono. Correo y WhatsApp ocultos hasta que existan `SUPPORT_EMAIL`/`SUPPORT_WHATSAPP` en `BuildConfig` (Jorge). Decisiones D-33b a D-33e en `docs/revision-jorge.md`.
- A evitar: pruebas de Compose con Robolectric en un paquete que corre antes que `integration/`: dejan Conscrypt instalado en la JVM y `ConnectionIntegrationTest` (certificado no confiable) falla con `JarVerifier`/`SecurityException` en el JDK 21 de Oracle. Las pruebas de UI van en `androidTest`.
- A recordar: el JDK 21 de Oracle (`C:\Program Files\Java\jdk-21`) corre todas las compuertas, capturas incluidas; no hay JDK 17 en el equipo de Diego. Semgrep no está instalado: lo corre la CI.
- A recordar: el frame de Figma se abre sin sesión en el navegador con `?node-id=`; 86_Ayuda es `298:7902`. Así no se gastan llamadas del MCP de Figma (plan Starter).
- Estado (2026-11-21, noche): nv-32 Reseñas (Diego) en `feat/nv-32-reviews`: 68_PostVisita → 78_ResCom → 69_Publicado (un solo ViewModel por pasos), 77_ResPend, 79_MisRes con eliminar + Deshacer de 5 s y 80_ResLugar con filtros, Útil y Reportar. Entradas: filas en Perfil y «Ver reseñas» en la ficha. Sin probar contra staging (fin de semana) ni en teléfono; falta una cuenta con check-ins. Decisiones D-32b a D-32h en `docs/revision-jorge.md`; pendientes del backend: catálogo de chips y distribución por estrellas.
- A evitar: `x in mapa` sobre un `ConcurrentHashMap` en Kotlin llama a `contains(value)` y no compila (KT-18053); usar `containsKey`.
- A evitar: en `ProfileContent` y demás Composables, los parámetros con valor por omisión van después de `modifier` (lint `ModifierParameter`); si no, se dejan obligatorios.
- A recordar: los números de las vistas previas van como argumento con nombre o constante; detekt (`MagicNumber`) no excluye los `@Preview`.
- A recordar: una espera que debe sobrevivir a la pantalla (Deshacer) corre en `@ApplicationScope`; en las pruebas se pasa un `TestScope` con el despachador de `MainDispatcherRule` para mover el reloj.

- Estado (2026-11-22): nv-31 Recuerdos y postales (Diego) en `feat/nv-31-memories`, apilada sobre nv-32: 73/74/76 (álbum), 71 (cámara del sistema), 72 (postal dibujada en la app y subida), 75 (detalle con Compartir, Descargar y Eliminar) y 70 (Nuevo momento). Sin probar contra staging ni en teléfono. Decisiones D-31b a D-31f en `docs/revision-jorge.md`.
- A evitar: con `Response<T>` en Retrofit un 4xx no lanza `HttpException`: `safeApiCall` lo da por bueno. Traducir con `mapApiError` (lo hace `MemoriesRepositoryImpl` para el 202 + `Location` de `POST /postales`).
- A evitar: `TakePicture` con `CAMERA` declarado en el manifiesto (lo mete ZXing) lanza `SecurityException` si el permiso no está concedido: pedirlo antes.
- A recordar: Robolectric no soporta `ImageDecoder` (`DecodeException: Only supported on Android`); `BitmapFactory` sí. `ContentResolver` de Robolectric tampoco abre `file://`.
- A recordar: `android.media.ExifInterface` no tiene `latLong` como propiedad: `getLatLong(FloatArray(2))` y GPS con `setAttribute` en formato racional.

- Estado (2026-11-22, tarde): #42 (nv-33) y #43 (nv-32) integrados; #45 (nv-31) con base `main`, CI verde y **bloqueado por la regla de `main` (aprobación de Osmar)**. Staging encendido: las 22 pantallas de Diego y 44/45 de nv-25 probadas en el Xiaomi con cuentas QA → 87/162 = 53,7 %. Arreglos de esa prueba y del Boceto 2 (términos → Ayuda, Momento y Reseña en el "+") en `feat/boceto2-iconos-fotos`.
- A evitar: integrar a `main` sin la aprobación de Osmar: la regla «main: solo con aprobación de Osmar» está activa (code owner, se descarta con cada push). No se salta con `--admin` ni desactivándola.
- A recordar: en el Xiaomi `svc wifi disable` no apaga el Wi-Fi (MIUI); usar `cmd wifi set-wifi-enabled disabled|enabled`. Sin red la app pone la pantalla global 89_SinConexion encima de todo.
- A recordar: la moderación de staging rechaza a veces textos repetidos («el texto no cumple las normas»), 422 con `campos[texto]`.

- Pausa (2026-11-22, noche): rama `feat/cuenta-social-descubrir` (sale de #51). Hecho y compilando (ktlint, detekt, lint): 83_Insignias con `GET /usuarios/yo/insignias` real (Cuenta 17/17 al probar en teléfono) y 07_EncuentraAmigos (`POST /personas/contactos`, `READ_CONTACTS` en contexto, entrada «Mis contactos» en Agregar amigo). Falta: pruebas unitarias + capturas (grabar), UI en el Xiaomi y staging, PR. Después: nv-25 (42_Compartir, 43_CrearGrupo, 46_Grupo, 48_Votar, InvitarPlan), nv-17 (14_MeApunto/29_PlanAmigo con un momento con plan, 15_Crear a mano), variantes de Detalle; iconos y fotos del paso 2. Sin API: historias, reacciones, chat 1 a 1; mapa (D25) y Sello sin filtro.
- A recordar: #45 y #51 esperan la aprobación de Osmar (regla de `main`); no se integran sin ella.

- Estado (2026-11-23): rama `integracion/todo` (PR #67) une `main` con #52 (Jorge), #53 (Borre), #56/#57/#59/#58 (Diego: nv-23/24/30/26) y #48/#55/#60 (nv-34/35/37). Sobre ella, nv-25 de Jorge: 46_Grupo, 48_Votar, 43_CrearGrupo (y modo invitar) e InvitarPlan, con `GroupMembersRepository` y `VotesRepository`. 734 pruebas JVM, detekt, ktlint y los 5 scripts en verde; 75 instrumentadas en el Xiaomi, todas verdes. Falta probar lo nuevo contra staging para sumarlo al %. Sigue en 87/162 en `main`.
- Decisión: integrar todo en una rama y un PR para que Osmar apruebe una sola vez; al entrar, los PR de cada quien se cierran solos. En specs con conflicto manda lo implementado y se conserva la conciliación de Borre (contrato vivo, endpoints aún sin consumir como pendientes).
- Decisión: tema oscuro `tertiaryContainer = MintDeep`; era igual a `surface` y las 29 píldoras de estado sin colores propios no se veían. `InfoBanner` pinta el ícono con `colorScheme.primary`.
- A evitar: un repositorio con más de 16 funciones (detekt `TooManyFunctions`); separar por tema (grupos, integrantes, votaciones) desde el inicio.
- A evitar: recargar con `load()` después de poner un aviso de error: `load()` lo borra. Usar `reload(clearError = false)`.
- A evitar: `onNode(hasText(...))` cuando el texto sale dos veces (chip y vista previa); acotar con `hasAnyAncestor(hasTestTag(...))` y `useUnmergedTree = true`.
- A recordar: en el Xiaomi el teclado abierto tapa los avisos de arriba en pruebas de UI; cerrarlo con `LocalSoftwareKeyboardController` antes de comprobarlos.

- Estado (2026-11-23, tarde): #67 integrado por Osmar. #68 (`feat/seguridad-95`, base `main`) trae: constitución E-04 a E-07; pinning, `FLAG_SECURE`, root/depurador; SQLCipher con migración probada con datos reales; biometría opcional; CI con Semgrep (paquetes explícitos) y OSV bloqueantes, SBOM, MobSF y release firmado si hay secretos; Perfil 81–84 como Figma; me gusta, comentarios, reacciones e historias (nv-17); mapa 32_ExpMapa con osmdroid. % real 95/162 tras probar con staging.
- Decisión (Jorge, 2026-11-23): osmdroid para D25; root/depurador avisa en debug y bloquea en release; biometría opcional en Ajustes.
- Decisión: contadores, bio y número de nivel de `/usuarios/yo` en memoria (`ProfileExtras`), no en Room: la versión 6 la reserva `nv-56` (Borre).
- A evitar: SQLCipher 4.6.1 `rawExecSQL` solo compila (no ejecuta) y un `PRAGMA` sobre la base adjunta va a otra conexión; usar `execSQL` para ATTACH/DETACH, `rawQuery(...).moveToFirst()` para `sqlcipher_export`, abrir con `CREATE_IF_NECESSARY` y fijar `user_version` abriendo la base cifrada aparte.
- A evitar: `semgrep --config=auto` exige métricas; usar paquetes explícitos (`p/kotlin p/java p/secrets p/python p/github-actions p/owasp-top-ten`).
- A evitar: manejar formularios largos del teléfono con `adb input`: el teclado y el «atrás» sacan la app y el texto cae en el launcher. Preferir pruebas de UI.
- A evitar: probar en el teléfono de Jorge flujos que mandan su ubicación real o su agenda (alta del negocio paso 3, EncuentraAmigos) sin su visto bueno.
- A recordar: el MCP de Figma (Starter) se acaba; los frames se ven con Playwright en `figma.com/design/...?node-id=` y Ctrl+rueda para acercar.
- A recordar: en staging el 422 de `POST /planes/generar` es «sin lugares cerca»; los niveles 1 a 3 del backend se llaman igual («Explorador»).
- Estado (2026-11-23, 16:10): 32_ExpMapa probado con staging en el Xiaomi (pines reales en Tula, tarjeta, Ver detalle, A mi plan, Buscar en esta zona, filtro): % real 96/162. Arreglado: «Buscar en esta zona» salía sin mover el mapa (osmdroid avisa al acomodarse; ahora `MapArea.differsFrom` exige cambio de zoom o 15 % de desplazamiento) y pines propios `ic_map_pin` con el color del tema. Explorar y fichas con lugares reales, bien.
- Pausa (2026-11-23, 16:15): sin commit `core/designsystem/Buttons.kt` (botón con borde: relleno lateral `Spacing.L` y una línea con puntos; «Cómo llegar» se partía junto a «Llamar»). Falta regrabar las capturas (`-Proborazzi.record=true`; cambia `32_exp_mapa_tarjeta_chica_letra_grande`), revisar el diff de imágenes y hacer commit. Siguiente: punto 22 de `docs/pruebas-telefono.md` (la cuenta con sesión tiene 0 amigos: entrar con QA A), Inicio «Cerca de ti» vacío con lugares a 1 km, avisar a Osmar del 422 de `/planes/generar` con lugares cerca.
- A recordar: en Git Bash, `adb shell uiautomator dump /sdcard/...` necesita `MSYS_NO_PATHCONV=1`; `adb` está en `%LOCALAPPDATA%/Android/Sdk/platform-tools`, no en el PATH.
- A evitar: explicar el 422 de `/planes/generar` por falta de lugares: el 2026-11-23 falló con 15+ lugares abiertos a menos de 2 km.
- Estado (2026-11-24, 01:45): #67 ya en `main`; #68 con CI verde y la regla de `main` ahora pide 0 aprobaciones (solo CI `gates` al día). `Buttons.kt` en `78d4e39` con capturas regrabadas. Punto 22 probado con QA A/B: me gusta, comentar, responder, borrar, 13_Reacciones, historias y visor → % real 98/162 (60,5 %). Arreglado: el conteo de comentarios no se movía (`commentsDelta`), «Ver más comentarios» con `siguiente_cursor: ""` y el 422 mostraba «Datos inválidos» en vez del motivo de `campos[texto]`.
- Estado (2026-11-24, 02:00): InvitarPlan y 45_AgregarGasto/La vaca probados con QA A/B → 100/162 (61,7 %). Arreglado 26_PerfilAmigo: `GET /personas/{id}` manda `nivel` como objeto `{numero, nombre}` (antes texto); el DTO acepta los dos con `JsonElement`.
- A recordar: `PATCH /grupos/{id}/integrantes/yo` acepta `confirmado` o `declinado`; `POST /planes` pide `llega` en ISO 8601 con zona.
- Estado (2026-11-24, 03:00): #68 fusionado en `main` (`a7bf1da`). PR #71 `integracion/negocio` = #69/#70 de Diego sobre `main` (conflicto de `strings.xml` resuelto con los dos lados) + arreglo del alta: la API exige el consentimiento `datos_negocio` antes de documentos y CLABE (`422 consentimiento_requerido`) y la app no lo pedía; ahora hay casilla en el paso de documentos que manda `POST /usuarios/yo/consentimientos` con las versiones de `GET /configuracion`.
- A recordar: el backend está en `../wherever-backend` (hacer `git fetch`: el checkout local es viejo); leer su código antes de adivinar contratos. Expediente del negocio: 10 subidas por hora por usuario.
- A evitar: valores por defecto en DTOs de petición que la API necesita recibir: `ApiJson` no codifica los valores por defecto (`datos_negocio = true` no viajaba; lo atrapó la prueba con MockWebServer). Pasar el valor explícito o quitar el defecto.
- Para Osmar (backend): `POST /negocios/{id}/documentos` da 503 «el expediente no está disponible» en staging (bloquea enviar a revisión y todo Modo negocio); `GET /inicio` da `recomendaciones: []` con lugares a metros; algunas respuestas con `padre_id` dan 422 «no cumple las normas» con textos inocentes; 422 de `/planes/generar` con lugares cerca.
- A recordar: para una historia de QA B por API: `POST /imagenes/subida` (tipo `image/jpeg`) → formulario a S3 → `POST /imagenes/{id}/confirmar` → `POST /postales` (202, sin cuerpo; el id sale de `GET /postales`) → `POST /momentos {postal_id}`. Una imagen o postal solo se usa una vez (409).
- A evitar: correr todas las unitarias locales con el JDK 17 del scratchpad en paralelo con otros Gradle: MockK falla al adjuntarse a la JVM (`Could not self-attach`, 15 fallos en negocio y ayuda); por clase también fallan; la CI en Ubuntu es la fuente.

## Reparto entre cuatro y revisor único (2026-11-22)
- Estado: reparto de lo que falta entre Jorge (nv-20, nv-21, nv-25 y lo compartido), Diego (nv-23, nv-24, nv-26, nv-30, nv-37), Borre (nv-35, nv-36, nv-38) y Osmar (nv-17, nv-27, nv-29 y backend). Listas en `docs/equipo/`. Avance al corte: 63/162 en `main`.
- Decisión (Osmar): solo Osmar aprueba los PR a `main`. `CODEOWNERS` = `@OsmarYahir @WhereverApp2026` y regla `.github/rulesets/main.json` (1 aprobación de code owner, se anula con commits nuevos, CI `gates` en verde y al día, conversaciones resueltas, sin push directo ni force push), sin excepciones. Porqué: 15 commits entraron a `main` sin PR el 2026-11-19.
- Decisión: la cuenta dueña `WhereverApp2026` solo la usa Osmar, para aprobar sus propios PR. Porqué: GitHub no deja aprobar un PR propio, y con la cuenta dueña cualquiera podía saltarse la regla (Diego abría sus PR con ella).
- Límite: en un repo de cuenta personal no se puede restringir quién presiona "Merge"; la regla lo cubre exigiendo la aprobación.
- A evitar: activar la regla antes de integrar este `CODEOWNERS`, porque el code owner sería Jorge.

## Planes pasa a Borre: itinerario (2026-11-22)
- Estado: rama `spec/planes-itinerario` (solo `.md`). Planes (nv-23, nv-24, nv-26, nv-30) pasa de Diego a Borre, por acuerdo del equipo según Borre. `docs/itinerario-planes.md` fija 6 fases: 0 specs al día, 1 Room (`nv-56`), 2 nv-24, 3 nv-23, 4 nv-26, 5 nv-30. Reparto actualizado en `CONTRIBUTING.md`, `docs/pendientes.md` y `docs/equipo/`. Puertas: SPECS-OK, SDD-OK, routes OK, critic PASS.
- Hallazgo: las specs de Planes no se conciliaron con nv-48. nv-23, nv-24 y nv-28 siguen "sin código" y "Pendiente de backend"; nv-26 y nv-30 tienen el contrato viejo; nv-48 eligió "Sin cambios en Room" sin excepción documentada; nv-48 sigue sin firma. Las puertas no lo detectan porque solo revisan la estructura.
- Decisión: conciliar las specs (Fase 0) antes de escribir código. Porqué: metodología SDD; sin eso no se sabe qué falta en cada frame.
- Estado (Fase 0): specs nv-23, nv-24 y nv-28 conciliadas con nv-48 (lo hecho marcado con rutas reales; lo que falta, abierto); nv-26 y nv-30 con el contrato real; `specs/README.md` (18 frames, D29 resuelta, D31 en curso) y `docs/avance.md` al día. Contrato leído de una copia de `wherever-backend/docs/endpoints.md` del 2026-11-22. Falta: decisiones 1-5 con Osmar en el PR y la spec `nv-56`.
- Decisión: la conciliación deja la firma de Jorge del 2026-11-06 y agrega "Revisor de la conciliación: Osmar" sin marcar. Porqué: AGENTS §2, borrador con evidencia; solo se firma con revisor indicado.
- Hallazgo: el check-in lo inicia la persona (`POST /checkins` con QR del mostrador o ubicación), no el negocio; existe `GET /planes/{id}/paquete-offline` para el modo sin red; `GET /planes` no trae el estado (Reservado, En grupo) que pide Mis planes.
- A evitar: tomar una spec del reparto sin revisar `docs/equipo/` de `main` actualizado; el reparto cambió el mismo día.
- Estado: `specs/nv-56` (Planes sin conexión, Room v6) escrita y revisada contra el código; SPECS-OK con 53 specs. Tablas `plan`, `plan_tab_entry`, `plan_stop`, `plan_transfer`, `plan_draft`; `PlansCleaner` como `SessionCleaner`; paquete sin conexión con `ETag` y máximo una vez cada 30 min por plan.
- Decisión: sin red las ediciones se intentan y, si fallan, no cambian nada; no se encolan ni se apagan botones. Porqué: cada edición exige `If-Match` y un 409 obliga a recargar; y nv-16/nv-40 decidieron que el monitor de red solo informa (daba falsos "sin conexión" en datos móviles).
- Hallazgo de la revisión: `89_SinConexion` es una capa sobre toda la app que solo se cierra con "Atrás"; `GET /planes` devuelve `PlanDto` sin garantía de paradas (no debe pisar el detalle); registrar una migración toca `core/di/AppModule.kt`, que según `CONTRIBUTING.md` requiere Issue a Jorge.
- A evitar: escribir una spec que toque `core/di`, `navigation/`, `core/network` o `app/build.gradle.kts` sin prever el Issue a Jorge en su §7.
- Decisión: Room guarda `paquete-offline` aunque la respuesta diga `Cache-Control: no-store`. Porqué: esa cabecera es para cachés HTTP; guardarlo en la app es el propósito del endpoint, y OkHttp no tiene caché.
- A recordar: el índice de specs de `specs/README.md` termina en nv-39; nv-40 a nv-56 no están listadas.
- A evitar: heredocs largos con `cat > archivo <<'EOF'` en la herramienta Bash: falló con "unexpected EOF" y no escribió nada. Usar Write.
- A evitar: `|` dentro de una celda de tabla Markdown, aunque esté entre comillas invertidas: parte la columna.
- A recordar: `python` no está en el PATH de Git Bash en este equipo (alias de la Microsoft Store).

- Estado (2026-11-22): nv-23 Crear plan con IA (Diego) en `feat/nv-23-ai-plan`: IAPalabra, 17_AjustaPlan y Generando 1/4 a 4/4 sobre `POST /planes/generar` (base nv-48). Decisiones D-23a a D-23e en la spec. Sin probar contra staging.
- A evitar: `MIN_STOPS`/`MAX_STOPS` ya existen en `feature/plans/ui` (edición, 6 paradas); los de la IA son `AI_MIN_STOPS`/`AI_MAX_STOPS`.
- A recordar: un Composable que regresa valor va en minúscula (lint `ComposableNaming`), p. ej. `sparkleIcon()`.

- Estado (2026-11-22): nv-24 Plan, detalle y edición (Diego) en `feat/nv-24-plan-detail` (sobre nv-23): 39_Plan, 40_Cambiar, 41_AgregarParada y CrearPlan (`ManualPlanRoute`). Decisiones D-24a a D-24f en la spec.
- A recordar: las horas en capturas dependen de la zona del equipo (Windows local, Linux UTC en CI); las pantallas con horas reciben `zone` y las vistas previas pasan `PREVIEW_ZONE`.
- A evitar: pedir la ficha del lugar después de guardar o crear un plan: `PlansIntegrationTest` espera una sola llamada. `toPlan(lookupMissing = false)` al guardar.

- Estado (2026-11-22): nv-30 parcial (Diego) en `feat/nv-30-checkin` (sobre nv-24): check-in real y 26_CheckinOk en `feature/checkin`, «Cómo llegar» con la app de mapas. 13, 14, 15 y 18 esperan D25. `LocationProvider` sin precisión (D-30c).
- A recordar: el conector de Figma (plan Starter) tiene límite de llamadas; si se acaba, abrir el frame en el panel del navegador con `?node-id=` y arrastrar el lienzo con la mano.

- Estado (2026-11-22): nv-26 Vaca virtual (Diego) en `feat/nv-26-vaca`: 28_Vaca, variantes y 45_AgregarGasto en `feature/vaca` contra `/grupos/{id}/vaca`, gastos y deudas. Decisiones D-26a a D-26e en la spec.
- A recordar: `deudor`, `acreedor` y `pagado_por` se leen como id o como objeto (`JsonElement`) porque la doc no dice la forma.

- Estado (2026-11-22): nv-34 Negocio, registro (Osmar, hecho por Claude con su autorización) en `feat/nv-34-business`: 43 a 47 en un asistente que retoma en `paso_alta`; entrada «Registrar mi negocio» en Ajustes. Sin probar contra staging. Decisiones D-34a a D-34d y bloqueos en `docs/revision-jorge.md`.
- A evitar: un campo de un DTO de petición con valor por omisión no viaja (`ApiJson` no codifica los valores por omisión). Lo que la API exige va sin valor por omisión (`BizPointDto.type`).
- A evitar: helpers de prueba con nombres genéricos (`sampleDraft`, `FakeLocationProvider`) ya existen en `testing/`; buscar antes de crear uno.
- Estado (2026-11-22): nv-35 Negocio, panel, reservas y check-in (Osmar, hecho por Claude) en `feat/nv-35-business` (sale de nv-34). Modo negocio con `NavHost` y barra propios (Panel, Reservas); 48, 49, 50 y 56 contra la API real. Sin probar contra staging. Decisiones D-35a a D-35j y bloqueos en `docs/revision-jorge.md`; QR en el Issue #54.
- A recordar: los IDs de los frames de Figma salen de `get_metadata` del canvas `96:130` (respuesta enorme: filtrarla con Python por `name`); mapa de negocio en `docs/revision-jorge.md`.
- A evitar: datos de ejemplo de las vistas previas dentro de cada pantalla: detekt marca cada número (MagicNumber). Juntarlos en un archivo `*Samples.kt` con la supresión justificada.
- A evitar: en `strings.xml`, los `plurals` en español piden también `many` (lint `MissingQuantity`).

- Estado (2026-11-22): nv-37 Cupones y cupo (Diego) en `feat/nv-37-business` (sobre nv-35): 53, 54 y 55 con la API real. Decisiones D-37b a D-37f en la spec.
- A evitar: un `%` suelto en `strings.xml` rompe lint (`StringFormatInvalid`); usar `formatted="false"`.

- Estado (2026-11-23): nv-36 Reseñas y momentos del negocio (Diego, a pedido suyo; reparto: Borre) en `feat/nv-36-business` (sobre `integracion/todo`): 51, 52 y NegMomentos con la API real, pestaña Reseñas. Decisiones D-36b a D-36f en la spec. Sin probar contra staging.
- A evitar: fiarse del nombre del campo en la petición para leer la respuesta: el `PATCH` de momentos manda `agradecido` y la respuesta trae `agradecido_por_negocio`. Revisar la forma del objeto en `endpoints.md`.

- Estado (2026-11-23): nv-38 Perfil, fotos y cobros del negocio (Diego, a pedido suyo; reparto: Borre) en `feat/nv-38-business` (sobre nv-36): 58, Datos y horario, 87, 88, 57, 89 y 90 con la API real; pestaña Negocio; salidas a Inicio y Login. Decisiones D-38b a D-38h en la spec. Sin probar contra staging.
- A evitar: escribir scripts de Python con texto en español por la entrada estándar de Bash: la consola cambia la «Ñ» y el parche no encuentra el texto. Guardarlos en el scratchpad y correrlos con `python -X utf8`.
- A evitar: nombres de prueba con `;` o `:` entre comillas invertidas: Kotlin/JVM no los acepta.

- Estado (2026-11-24): `fix/nv-25-chat-baja-al-nuevo`. ChatAmigo y ChatGrupo bajan al mensaje nuevo solo si se veía lo último (`firstVisibleItemIndex <= 1` con `reverseLayout`); si se leía algo viejo no se mueve. El sondeo de ChatAmigo pregunta al reanudar y luego cada 5 s (antes esperaba 5 s, y al volver de InvitarPlan la invitación tardaba en aparecer). Prueba nueva en `DirectChatViewModelTest`. Verificado con JDK 17: ktlint, detekt, `assembleDebug`, 842 pruebas (16 fallos de siempre por MockK en Business/Help, solo local). Sin probar en teléfono.
- Estado (2026-11-25): `main` integra con `merge --no-ff` setup-java 6.3.0, serialization 1.13.0, roborazzi 1.79.0, mockk 1.14.12, el arreglo del chat, `chore/ci-devsecops` (CodeQL y SBOM de Gradle, además del de anchore), `feat/nv-31-memories` (docs) y `feat/nv-17-feed` (ya superada: lado de `main`). % real 101/162 = 62,3 % (ChatAmigo). Tabla por área en `docs/avance.md`, reparto en `docs/pendientes.md`. `cambios-restricciones-y-avance.diff` no existe en el equipo: no se aplicó nada.
- Decisión: coil 3.6.3 y AGP 9.5.2 fuera. Porqué: coil 3.6.3 arrastra Compose UI 1.12, que exige SDK 37 y AGP ≥ 9.1 (`checkDebugAarMetadata`). Entran juntos al subir a SDK 37.
- Decisión: en el conflicto de Semgrep del registro gana la versión de `main` (paquetes explícitos), no `--config=auto` de `chore/ci-devsecops`, que exige mandar métricas.
- Hallazgo (negocio): nv-34 a nv-38 están completos en código y en `main` (Diego hizo f0134e1, 64f56de, aa81281, cdc01fa y a6b37c5; Jorge, el consentimiento de nv-34). Ninguna pantalla se ha probado contra staging, por el 503 de `POST /negocios/{id}/documentos`; por eso cuentan 0/27.

## nv-29 Cupones (2026-11-25, Borre)
- Estado: rama `feat/nv-29-cupones`. Spec conciliada con el contrato real (nv-61) y comprobada en staging; `feature/coupons` con 29_Cupones, 47_DetCupon y las 3 variantes; entrada desde el atajo Cupones de Perfil. Verificado: ktlint, lint, Konsist, pruebas de Cupones, Perfil y seguridad, 24 capturas de Roborazzi; suite completa y `koverVerifyDebug` en verde; detekt en la CI (PR #75). En el Samsung SM-A315G contra staging con la cuenta QA B (2026-11-26): los dos cupones de Restaurante Cafe Madero, detalle con condiciones, código de canje real con cuenta regresiva, Copiar, Ver lugar y Reservar.
- A evitar: concluir que staging "no tiene" algo porque una consulta salió vacía. `GET /cupones/cerca` desde el centro de la CDMX vacío solo dice que no hay cupones cerca de ese punto (Cafe Madero está en Tula), y la cartera vacía de la cuenta Borre solo dice que esa cuenta no guardó ninguno. Antes de anotar un bloqueo, preguntar qué datos de prueba hay y con qué cuenta. Los cupones guardados están en QA B y QA C; Modo negocio funciona con la cuenta Prueba QA (rol `comerciante`, dueña de Cafe Madero); el 503 del expediente solo afecta un alta nueva.
- Decisión: el cupón no "se aplica solo al reservar" (D-29a). Porqué: `POST /reservas` no tiene campo de cupón; se usa con el código de canje de 5 min que valida el negocio.
- Decisión: sin Room para cupones (D-29b). Porqué: mismo criterio que nv-23, nv-24 y nv-26; Room para planes y cupones va con nv-56 si el equipo lo pide.
- Hallazgo: nv-34 lee `requiere_refresh` al crear el negocio pero no lo usa, y el `Authenticator` solo renueva ante 401: con el 403 del rol `comerciante` el alta se atora (anotado en `docs/pendientes.md`).
- A evitar: `-Proborazzi.record=true` regraba **todas** las capturas con diferencias de fuentes de este equipo; después de grabar, restaurar con `git checkout` las que no son del slice.
- A evitar: nombres de vistas previas o de textos que ya usa el negocio (`CouponsPreview`, `coupons_title`): Kotlin da "overload resolution ambiguity" y `check_strings.sh` marca duplicados. En cupones del consumidor se usa el prefijo `Wallet`/`coupons_wallet_`.
- A evitar: `"${n}"` dentro de `Text(` en un Composable: Konsist lo toma por texto fijo. Usar `n.toString()`.
- A recordar: el único JDK del equipo es el 25 (JBR); detekt 1.23 no corre con él. Sin JDK 17 local, detekt lo valida la CI.
- A recordar: el teléfono de prueba tiene la app de la tienda (`com.wherever.mobile`, otra firma). La de depuración se instala aparte como `com.wherever.mobile.qa` con un init script fuera del repo que agrega `applicationIdSuffix '.qa'` (sin `google-services.json` no rompe nada). La firma de release no se toca.
- A recordar: en Git Bash, `adb shell uiautomator dump /sdcard/...` necesita `MSYS_NO_PATHCONV=1`.

## nv-57 correcciones de la prueba en teléfono (2026-11-26, Borre)
- Estado: rama `fix/negocio-detalles`. 48_NegPanel: «Aún no tienes reservas esta semana.» en lugar de rayas planas, «Sin reseñas esta semana» en lugar de «0.0 ★ (+0)» y los requisitos del Sello con texto en lugar de la clave de la API (probado en el Samsung). 33_Detalle: «Llamar» baja de renglón cuando el texto medido con `ButtonText` no cabe (captura `33_detalle_acciones`). Probado: 87_NegGaleria sube fotos con Prueba QA (4 de 10, persiste).
- A evitar: decidir un acomodo por la escala de letra (`fontScale > 1.15`): el Samsung de prueba tiene letra 1.1 y pantalla ampliada y el botón seguía cortado. Medir el texto con el estilo real contra el ancho disponible.
- A evitar: dar por cerrado un slice sin `lintDebug`; en nv-30 Lint (UseKtx en `Bitmap.createBitmap`) solo falló en la CI.
- Hallazgo: tres cosas que parecían errores eran datos: el «recuadro gris» del Panel es la portada de prueba (naranja con marco blanco) bajo la capa oscura; el aviso «cortado» de la galería es contenido con scroll; el nombre «Cafe Prueba QANegocio de prueba de la app» se escribió así (el alta manda nombre y descripción por separado).
- Decisión: `requiere_refresh` no se arregla en `feature/business`. Porqué: forzar el refresh fuera del candado de `TokenRefreshAuthenticator` puede reusar un refresh rotado y cerrar todas las sesiones; va por Issue a Jorge (`core/network`).
- A evitar: tocar el teléfono mientras la persona lo usa; antes de cada gesto, leer qué pantalla está al frente y, si cambió sin que yo la moviera, detenerse.
- A recordar: «Cafe Prueba QA» (cuenta Prueba QA) está en revisión; sus fotos no salen en Explorar hasta que un administrador lo apruebe.

## nv-30 mapas del plan (2026-11-26, Borre)
- Estado: rama `feat/nv-30-mapas`. 13_Mapa y 14_MapaFull con osmdroid: pin numerado por parada (coordenadas de `GET /lugares/{id}`), línea recta entre paradas, traslados reales del plan, «Cómo llegar» e «Iniciar ruta» a la app de mapas. Entrada: «Ver mapa» en 39_Plan. Verificado: ktlint, Konsist, pruebas de Planes, suite completa y `koverVerifyDebug`; en el Samsung con un plan de QA B (pin real en Tula, Iniciar ruta abre Google Maps).
- Decisión: 15_Llegar y 18_Navegando no se construyen (D-30f). Porqué: piden instrucciones calle por calle y tiempos por modo; osmdroid no calcula rutas y la API no las da. Inventarlas viola constitución §2.7. Hace falta que Jorge elija un proveedor de rutas (OSRM o GraphHopper) con su excepción de stack.
- A evitar: al restaurar las capturas que Roborazzi regraba por las fuentes, devolver también las de pantallas que el slice cambió a propósito (aquí 39_Plan y su variante «Paseo familiar» por «Ver mapa»). Antes de restaurar, listar qué pantallas tocó el slice y cuáles las reutilizan.
- A recordar: los planes de QA B en staging tienen una sola parada; para ver la línea y los traslados en el teléfono hace falta un plan con 2 o más.

## Portada de mapa sin foto (2026-11-26, Borre)
- Estado: rama `feat/portada-mapa` (nv-21, D-21a a D-21c). Sin foto, las tarjetas de Explorar, «Cerca de ti» y la portada de la ficha muestran el mapa de OSM de la ubicación real (teselas con Coil, `User-Agent` propio, pin y «© OpenStreetMap»). Probado en el Samsung contra staging.
- Hallazgo: staging no tiene fotos de negocios (`foto_portada: ""`, `fotos: []` en todos); solo las sube el dueño desde 87_NegGaleria. No era un error de la app.
- A evitar: fijar números esperados en una prueba con una estimación mental (las teselas de Cafe Madero estaban mal); calcularlos antes con una herramienta.
- A evitar: agregar una cadena sin buscar si ya existe (`map_attribution` ya estaba en Explorar); `check_strings.sh` marca duplicados y el segundo `sed` borra el que no es.

- Estado (2026-11-29): Social probado contra staging en el Samsung SM-A346M (Diego): 25_MiCodigo (escanear), 42_Compartir, `ChatAmigo · *`, las dos variantes de GrupoChat y 47_PuntoMedio → 110/162 (67,9 %). En Social solo faltan 07_EncuentraAmigos y su variante (agenda real, #17).
- Estado (2026-11-29, noche): Planes probado contra staging: 13_Mapa, 14_MapaFull, `Plan · *` y `Vaca · todos pagaron` → 114/162 (70,4 %). Generando 4/4 sigue abierto: staging solo tiene negocios en Tula y la generación usa la ubicación del teléfono.
- Estado (2026-11-29, noche): Detalle de lugar probado contra staging: `Detalle · *` con reserva y 27_Cancelar → 116/162 (71,6 %). 38_CambiarHora funciona pero no sigue el frame (no se cuenta).
- A evitar: cambiar o cancelar reservas de una cuenta QA que no creaste en la prueba: pueden ser de otra persona del equipo. Crear una propia y cancelarla al terminar.
- Hallazgo (2026-11-29, Inicio/Feed): staging no le manda `plan_id` de un momento a quien no es su autor (ni con plan público ni confirmado en el grupo): bloquea 29_PlanAmigo y 14_MeApunto. 13_Reacciones ignora `relacion` (siempre «Ver perfil»). Publicar un momento de prueba por API: subida → S3 → confirmar → `POST /postales` (202) → `GET /postales` → `POST /momentos`; los planes nacen `privado` y `visibilidad` solo acepta `privado` o `publico` con `If-Match`.
- A recordar: para probar Generando con la ubicación del teléfono, pedir permiso a quien lo presta, usar «Solo esta vez» y cerrar la app al terminar (el permiso se revoca).
- A recordar: la URL de staging que vale es la de CloudFront (`wherever.stagingApiBaseUrl` en `gradle.properties`); un `API_BASE_URL` viejo en `local.properties` (sslip.io) ya no responde y la app dice «No se pudo establecer una conexión segura».
- A recordar: la app de prueba se instala como `com.wherever.mobile.qa` con un init script fuera del repo (`applicationIdSuffix ".qa"` y, si hace falta, `API_BASE_URL` de staging en `afterEvaluate`). El login tiene `FLAG_SECURE`: la captura sale negra; se maneja con `uiautomator dump`.
- A evitar: escribir con `adb shell input text` sin revisar el árbol: si el teclado mueve el campo, el texto cae en el campo anterior. Escribir un campo, revisar con `uiautomator dump` y seguir.

## Pendientes de decidir
- Numeración única de pantallas: los frames repiten números con pantallas sin relación (D23).
- Proveedor de mapa y de catálogo de lugares: licencias (D25).
- Exclusión de Composables en Kover y numeración frente a `main`.
- Dudas de la maqueta frente a la API: `specs/README.md`.

## Mapa de fases
- `nv-00` = constitución, stack y gobernanza · `nv-01` = foundation (proyecto, tema, navegación, red segura, Room) · `nv-02` = molde Repository→ViewModel→UiState · `nv-03` = puerta de calidad incremental (advisory). Funcionalidades desde `nv-04`.

## CodeQL sin memoria (2026-11-27, Borre)
- Hallazgo: desde el 2026-11-26 CodeQL se caía a los ~49 min con «The hosted runner lost communication with the server» (#76, #79 y `main`), y a ratos pasaba en 4 min (#77). No eran errores del código: el paso «Compilar» dejaba vivos el daemon de Gradle (`-Xmx4g`) y el de Kotlin, y «Analizar» se quedaba sin memoria.
- Decisión: compilar con `--no-daemon` y `kotlin.compiler.execution.strategy=in-process`, y detener los daemons antes de analizar (`specs/nv-39` §2.7).
- A evitar: relanzar un CodeQL caído varias veces sin leer la anotación del job; «lost communication» es la máquina, no una falla del análisis.

## Caché de Robolectric en la CI (2026-11-28, Borre)
- Hallazgo: `ScreenshotTest` y `PostcardExifSecurityTest` fallaban a ratos en la CI con `MavenArtifactFetcher` → `IOException` (#77 dos veces, nv-29): Robolectric baja sus jars de Android de Maven Central en cada corrida y a veces la descarga falla. No es el código: el otro gate del mismo commit pasaba.
- Decisión: guardar `~/.m2/repository/org/robolectric` con `actions/cache` (v6.1.0 fijado por SHA), llave por `libs.versions.toml` y restauración parcial (`specs/nv-39` §2.2).
- A evitar: encadenar `git push` detrás de un comando de pruebas sin mirar su salida: el 2026-11-28 se subió #77 con la suite local en rojo (5 capturas bloqueadas por el Control de aplicaciones de Windows y un check-in inestable). Leer el resultado antes de subir.
- A recordar: en este equipo, Windows (Control de aplicaciones / Smart App Control) puede bloquear `libandroid_runtime.dll` de Robolectric: las capturas fallan en local con `UnsatisfiedLinkError` aunque en la CI pasen.

## Correcciones de documentos (2026-11-28, Borre)
- Corrección: este equipo sí tiene el SDK 37 (`platforms/android-37.0`, instalado el 2026-11-04); la nota de arriba («este equipo no tiene Android SDK 37») quedó vieja. El proyecto sigue en 36 por decisión del equipo hasta que todos los equipos y la CI lo tengan; subir a 37 con AGP y coil (#63, #65, #8–#12) es de Jorge.
- Corrección: el 503 «expediente no disponible» del alta se arregló en el backend (`0481d82`, 2026-11-25).
- A evitar: fusionar #65 (AGP 9.5.2) o #63 (coil 3.6.3) sueltos aunque estén aprobados: sus checks verdes son del 2026-11-23 y la decisión vigente es subirlos junto con el SDK 37.

## Refresco de ChatAmigo y GrupoChat (2026-11-29, Diego)
- Hallazgo (prueba en teléfono): la tarjeta de invitación de ChatAmigo solo pasaba a «se unió» al reabrir el chat, y el encabezado de GrupoChat no mostraba el nombre nuevo al volver de 46_Grupo.
- Decisión: el sondeo de ChatAmigo vuelve a pedir la primera página mientras haya invitaciones enviadas a la vista; GrupoChat vuelve a leer el grupo al reanudar el sondeo. Probado en el Samsung SM-A346M contra staging.
- A evitar: una prueba con un bucle de sondeo (`while (isActive) { delay }`) que falla antes de `stopPolling()` deja `runTest` girando para siempre y Gradle no termina. Parar el sondeo en `finally` y correr Gradle con `timeout`.

## 13_Reacciones con Agregar y Pendiente (2026-11-30, Diego)
- Hallazgo: la hoja de reacciones ignoraba `relacion` de `GET /momentos/{id}/reacciones` y siempre decía «Ver perfil».
- Decisión: sin relación → «Agregar» (`FriendsRepository.request`, un solo envío por persona) y la fila pasa a «Pendiente»; `solicitud_enviada` → «Pendiente»; amigos y solicitudes recibidas siguen con «Ver perfil». Probado en el Samsung SM-A346M contra staging → 117/162 (72,2 %).

## Cupones de monto y regalo (2026-11-30, Diego)
- Estado: `DetCupon · $50 en tu consumo` y `DetCupon · Postre de cortesía` probados contra staging → Otros 6/6, 119/162 (73,5 %).
- A recordar: QA A es dueña de Restaurante Cafe Madero (aprobado): puede crear cupones de cualquier tipo con `POST /negocios/{id}/cupones` y QA B guardarlos con `POST /cupones/{id}/guardar`. «Mostrar código» genera un canje de 5 min: no tocarlo si no se va a probar el canje.

## nv-59 estados reales del negocio (2026-11-29, Borre)
- Hallazgo: con «Cafe Prueba QA» ya aprobado, Modo negocio mandaba al paso 5 del alta y «Enviar solicitud» daba 409 `alta_cerrada` en bucle. La app conocía `publicado` (que el backend no usa) y no `aprobado` ni `pausado`; todo estado desconocido lo leía como `borrador`.
- Decisión: `BusinessState` con los cinco estados de `internal/negocios/model.go`, `UNKNOWN` para lo nuevo y `editable` (solo borrador y rechazado, como `editables` del backend). El Panel recibe `!editable`; el alta retoma solo `editable` o en revisión. Porqué: un estado nuevo debe caer del lado seguro (Panel), nunca en un alta que la API ya cerró.
- A evitar: muestras de prueba con valores que la API no manda (`publicado`): las pruebas pasaban y el error solo salió en el teléfono. Antes de fijar un enum de la API, leer las constantes del backend.
- A recordar: en el teléfono de prueba la app es `com.wherever.mobile.qa` (init script fuera del repo); instalar `com.wherever.mobile` deja una segunda app que no es la que se prueba.
## nv-61 primera configuración de reservas (2026-11-30, Borre)
- Hallazgo: un negocio recién aprobado no tiene `reservas_config`; «Horas y cupo» solo decía que no estaba configurado y «Recibir reservaciones» no tenía interruptor: desde la app nadie podía activar las reservas, y la disponibilidad pública salía `[]`.
- Decisión: sin configuración, 55_NegHoras propone cupo 10 y turno de 60 min y el primer `PUT` las activa (D-61a, decisión del usuario) con anticipo 0, política flexible, confirmación automática y cambios permitidos (D-61b): el `PUT` exige la configuración completa. «Recibir reservaciones» muestra «Configurar».
- A evitar: suponer que un `PUT` parcial basta: leer el `validate` del DTO del backend antes de armar el cuerpo. El primer intento dio 422 por cuatro campos obligatorios.
## nv-62 anticipo de la agenda (2026-11-30, Borre)
- Hallazgo: la reserva real de Borre no aparecía en 49_NegReservas: el backend manda `anticipo` como `{monto_centavos, tipo}` y `ReservationDto` lo esperaba como número. Con la agenda vacía no fallaba; la prueba usaba `"anticipo":7400`.
- Decisión: `AgendaDepositDto`; el dominio sigue en centavos. `ChargeDto` (`…/cobro`) se queda: ahí sí es número.
- A evitar (tercera vez hoy, con nv-60 y nv-61): escribir el JSON de prueba con lo que espera la app. Copiarlo de los `json:` del DTO del backend; una lista vacía en staging no prueba el contrato.
## nv-60 campo de hora y bloqueos (2026-11-30, Borre)
- Hallazgo: los campos `HH:MM` abrían el teclado numérico y el de Samsung no trae «:» (bloqueos, cupón, horario del alta). Ya escrita la hora, `POST /negocios/{id}/bloqueos` daba 422: `OffsetDateTime.toString()` omite «:00» de los segundos y la API (Go, RFC 3339) los exige. La hoja no avisaba porque el error iba a un Snackbar tapado por ella.
- Decisión: `TimeField` compartido (se escriben dígitos; los dos puntos los dibuja una `VisualTransformation` y el valor sigue en `HH:MM`); fecha y hora a la API con `DateTimeFormatter` `yyyy-MM-dd'T'HH:mm:ssXXX`; el error del bloqueo va en `BlockForm.error`.
- A evitar: `OffsetDateTime`/`ZonedDateTime.toString()` para mandar fechas a la API; `Instant.toString()` sí lleva segundos. Queda uno en `groups/ui/MeetingPointViewModel.kt` (área de Diego), por revisar.
- A evitar: una prueba de datos que copia el formato que produce el código en lugar del que exige la API: fijó el error en vez de detectarlo.
## nv-63 Panel con varios negocios (2026-11-30, Borre)
- Hallazgo: con nv-59 la cuenta de prueba ve sus dos negocios aprobados y salieron dos errores que con uno no existían: el selector (fila fija de chips) aplastaba al segundo chip y empujaba el Panel; y `BusinessPanelViewModel.load()` no cancelaba la carga anterior, así que el encabezado de un negocio salía con el chip de otro.
- Decisión: selector con `horizontalScroll`; `start` limpia el estado si cambia el negocio y `load` cancela el `Job` anterior. Prueba que falla sin el arreglo (respuesta vieja más lenta).
- A evitar: un ViewModel que cambia de llave (negocio, día, plan) y lanza cargas sin cancelar la anterior.
- A recordar: detekt (largo de línea 120, `ReturnCount` 2) solo corre en la CI; antes de subir, revisar los `.kt` cambiados con un conteo de caracteres (no de bytes).
## nv-64 QR del mostrador (2026-11-30, Borre)
- Hallazgo: «Por reseñar» sale de los check-ins del viajero (`POST /checkins`), no de las reservas; lejos del negocio solo hay check-in con el QR del mostrador, y la app del negocio no lo mostraba. Además, la llegada rechazaba el QR real (`wherever://checkin/…`) porque validaba el texto completo.
- Decisión: fila «QR del mostrador» en Negocio (`GET /negocios/{id}/qr`, `QrCode` de 25_MiCodigo; sin maqueta, D-64a para Jorge) y `checkinCodeFromQr` en la llegada.
- A recordar: con un solo teléfono, se captura el QR con `adb exec-out screencap` y se abre en la computadora para escanearlo desde la otra cuenta.
- A evitar: dar por hecho que «llegó» del negocio (código de reserva) y el check-in del viajero son lo mismo: son dos flujos y solo el segundo habilita la reseña.
## nv-58 códigos de 6 dígitos del correo (2026-11-27, Borre)
- Estado: spec en borrador en `feat/nv-58-codigos-correo`, sin código. El backend cambió los dos enlaces del correo por códigos de 6 dígitos (nv-91 verificar, 2026-11-25; nv-94 restablecer, 2026-11-27) y los dos ya están en staging: hoy la app no puede verificar el correo ni restablecer la contraseña.
- Decisión: una sola spec para los dos flujos, con un `CodeField` compartido; recuperar va directo a NuevaContrasena con el correo en la ruta; se quitan `EmailLink`, `PendingEmailLink`, VerificarCorreo y los hosts `restablecer`/`verificar` del manifiesto (el esquema `wherever://` se queda por `canje`).
- A evitar: dar por fijo un contrato del backend por su spec. nv-91 decía que restablecer «sigue con enlace» (D-1) y dos días después nv-94 lo cambió. Antes de escribir o codificar contra auth, revisar los commits recientes de `wherever-backend` y comprobar staging con una petición sin efectos (cuerpo vacío o sin sesión).

## nv-58 implementado (2026-11-29, Borre)
- Estado: código en `feat/nv-58-codigos-correo` (PR #84). 03_Recuperar manda el código y abre NuevaContrasena (`NewPasswordRoute(email)`) con código, contraseña, confirmación y «Reenviar código»; 04_RevisaCorreo (`CheckEmailRoute(email)`) verifica con el código. Sin `EmailLink`, `PendingEmailLink`, VerificarCorreo ni filtro de enlaces en el manifiesto. Falta la prueba en teléfono (depende de que staging mande correos) y la revisión de Osmar y Jorge.
- Decisión: implementar antes de que Osmar aprobara la spec, a pedido del usuario. Porqué: la cuenta de prueba «Borre» no puede reservar sin verificar el correo (403 `correo_no_verificado`) y eso bloquea 49_NegReservas y 50_NegCheckin.
- Decisión: 400 genérico (`solicitud_invalida` → `AppError.Unknown`), 410 o 422 con `codigo` = código no válido; 423 = bloqueado hasta reenviar (`codeProblem()` en `EmailCode.kt`). El código se limpia y la contraseña se conserva.
- A evitar: escribir una contraseña de ejemplo en una vista previa: `SourceSecurityTest` la marca como credencial (con razón).
- A recordar: `wherever://canje/{codigo}` no es un enlace de la app, es el texto del QR de canje; el filtro `wherever://` del manifiesto solo servía para los dos correos.
## Mi ubicación en 32_ExpMapa (2026-11-30, Borre)
- Hallazgo (prueba en teléfono): el mapa centraba en el usuario pero no lo marcaba, y no había forma de volver a su posición.
- Decisión (nv-65): con permiso, punto azul con halo y botón «Volver a mi ubicación» (`ic_wh_navigation`); sin permiso no aparece ninguno. La ubicación solo vive en el estado de la pantalla: no se guarda ni se registra. Probado en el teléfono contra staging.
- A evitar: un `GradientDrawable` sin `setSize` mide -1 y osmdroid no dibuja el `Marker`; cada capa del ícono necesita tamaño propio.
## Negocios probado en teléfono (2026-11-30, Borre)
- Estado: 22 de 27 pantallas de Negocios probadas contra staging con Prueba QA y Borre (`docs/pruebas-telefono.md` #38 a #42): alta, Panel, reservas, llegada, estadísticas, reseñas, momentos, cupones, horas, perfil, fotos, cobros, banco y fiscal. Faltan las variantes `NegCheckin · *` con anticipo. Cuentan en `docs/avance.md` al fusionar #88, #99, #101, #102, #103 y #104 (87,7 % al integrar). 34_Sello ya cuenta en `main` (120/162, 74,1 %).
- Decisión: probar con una rama local que junta los PR (`tmp/qa-nv58-nv59`, no se sube) e instalar como `.qa`; cada arreglo en su propia rama y PR.
- A evitar: dar por buena una pantalla porque su prueba de datos pasa. Hoy salieron seis contratos mal leídos (`aprobado`, segundos, `reservas_config`, `anticipo`, QR de check-in, carga sin cancelar): las pruebas copiaban lo que esperaba la app. La prueba en el teléfono con datos reales es la que manda.
- A recordar: «Por reseñar» sale del check-in del viajero, no de la reserva; quien reserva sin plan no tiene «Ya llegué» (pendiente de Jorge).

## Corte 142/162 tras integrar Negocios (2026-12-01, Osmar)
- Estado: #88 entró directo y #99, #101 a #106 y #84 entraron juntos por la integración #107, con una sola corrida de CI. `main` queda en 142/162 (87,7 %).
- Decisión: si hay varios PR en orden fijo, se juntan en una rama de integración con merge commit (no squash). Porqué: la regla de `main` exige rama al día, y de uno en uno serían 8 corridas de CI de ~18 min. Con merge commit, GitHub marca cada PR como fusionado.
- A evitar: resolver conflictos de `docs/pendientes.md` juntando las dos versiones, porque vuelven tareas que el último PR ya había cerrado. Toma la versión del PR de documentación más nuevo y agrega lo que falte.

## 07_EncuentraAmigos con agenda de prueba (2026-12-01, Diego)
- Estado: 07_EncuentraAmigos y `EncuentraAmigos · solicitud enviada` probadas en el emulador → Social 40/40, 144/162 (88,9 %).
- Decisión: probar «Buscar en mis contactos» solo en el emulador con contactos ficticios (`content insert` en `com.android.contacts`), nunca en un teléfono con agenda real: la app manda todos los números a staging.
- A recordar: QA C tiene el número ficticio +52 55 0000 0101 y `buscable_por_telefono` activo para esta prueba. QA Perm está en eliminación: no sirve para pruebas nuevas.
- A evitar: escribir con `adb shell input text` de un jalón en el emulador recién arrancado: pierde letras. Escribir en partes y revisar con `uiautomator dump`.

## Planes/IA: Generando 4/4 y check-in (2026-12-01, Diego)
- Estado: Generando 4/4 probado en el emulador (GPS en Tula) → Planes/IA 19/22, 145/162 (89,5 %). 26_CheckinOk sigue abierto; 15_Llegar y 18_Navegando esperan D25.
- Decisión: el check-in manda `precision_m` (D-30c); sin ella la API responde 422 «datos inválidos» a cualquier check-in por ubicación.
- A recordar: con `ACCESS_COARSE_LOCATION` el punto llega movido con radio de ~2 km y la API pide ≤ 100 m (D-30g): por ubicación no pasa; probar 26_CheckinOk con el código del mostrador.
- A evitar: diagnosticar un 422 solo con el mensaje de la pantalla; repetir el cuerpo contra staging muestra el `campo` que falla.

## Specs nv-68 a nv-91 de las rutas sin usar (2026-12-02, Osmar)
- Estado: 24 specs en borrador, sin ejecutar: 17 con frame en Figma (nv-68 a nv-84), 5 con diseño validado por Osmar (nv-85, nv-86, nv-88, nv-89 y nv-90), 1 mixta (nv-87) y nv-91 sin diseño. Índice en `docs/pendientes.md`.
- Decisión: Osmar (jefe del proyecto) valida el diseño del alcance nuevo en el canvas «Wherever — Maqueta móvil» (pantallas 112 a 122); ya no espera a Jorge. Porqué: lo indicó Osmar el 2026-12-02.
- Decisión: una spec por área (PR = 1 slice), numeradas desde nv-68 porque nv-66 es el PR #110 y nv-67 la tiene apartada Borre (check-in 409 y horas en UTC).
- Decisión: lo que el diseño validado pide y la API no tiene queda fuera (tamaños y extras del menú, platillo del día, «Agregar a mi plan», cupo de eventos, «Responder», resumen semanal); no se pide al backend. Porqué: lo decidió Osmar el 2026-12-02. Lo que tiene equivalente en la API se adapta (quitar teléfono = `buscable_por_telefono`, fin del evento = inicio + 2 h). Cada spec lo lista en «Diferencias con el diseño».
- A recordar: el 405 de `GET /usuarios/yo/privacidad` que salió en la comparación no está en la app (solo usa `PATCH`, que existe); nv-71 lo confirma en el teléfono antes de tocar código.
- A evitar: contar una ruta sin usar como pantalla faltante; las de alcance nuevo no suben el avance de 162.
- 26_CheckinOk (2026-12-01): hecho en el teléfono con el código del mostrador → Planes/IA 20/22, 146/162 (90,1 %). Para repetirlo: el dueño del negocio saca el contenido con `GET /negocios/{id}/qr`, se dibuja con ZXing `core` (ya en la caché de Gradle) y otra cuenta lo escanea; un check-in válido por día y negocio.

## Inicio/Feed 15/15 (2026-12-01, Jorge)
- Estado: `feat/nv-17-inicio-completo` con planes de amigos (`GET /planes/amigos`), 29_PlanAmigo, 14_MeApunto, `Historia · *` (corazón, responder con `momento_id`, Hacer mi versión) y 15_Crear. Probado en el Xiaomi contra staging (`docs/pruebas-telefono.md` #44). 151/162 = 93,2 % al fusionar.
- Decisión: los planes de amigos salen de `GET /planes/amigos` y no del `plan_id` del momento. Porqué: staging ocultaba `plan_id` a quien no es autor (#34); ya lo manda, pero el endpoint de planes trae paradas, costo y `yo.apuntado` en una sola llamada.
- Decisión: probar con una cuenta nueva (QA D, amiga de QA B) cuando falta la contraseña de QA A: la de `qa_accounts.json` dejó de servir (401) tras la rotación del 2026-12-01.
- A evitar: dos botones lado a lado con `weight(1f)` en el visor o en tarjetas: en 1080 px «Hacer mi versión» se corta. Apilarlos a lo ancho.
- A evitar: escribir credenciales con `adb input text` sin revisar qué campo tiene el foco: el teclado mueve el layout y la contraseña cae en el correo (y sale en el volcado). Pasar de campo con `KEYCODE_ENTER` (ImeAction.Next) y confirmar `focused`/`password` en `uiautomator dump`.
- A recordar: en el Xiaomi, `INSTALL_FAILED_USER_RESTRICTED` = «Instalar vía USB» apagado en Opciones de desarrollador. La `.qa` de otro equipo tiene otra firma: desinstalarla antes. El init script `.qa` debe desactivar `processDebugGoogleServices` (sin cliente `.qa` en `google-services.json`).
- A recordar: la historia se cierra sola a los pocos segundos; para tocar el corazón o el campo de respuesta, abrir y tocar por coordenadas enseguida (el foco del campo la pausa).

## Planes/IA 22/22: 15_Llegar y 18_Navegando (2026-12-02, Diego)
- Estado: `feat/nv-30-rutas` con `GET /geo/ruta` (backend PR #171): 15 con pestañas A pie / Coche / Bus y pasos, 18 con instrucción siguiente, recálculo y llegada → `ArrivalRoute`. Probado en el emulador y en el Xiaomi 2207117BPG contra staging (`docs/pruebas-telefono.md` #51). 162/162 = 100 % al fusionar con `main` (nv-69 #120 y Detalle de lugar #123).
- Decisión (D-30k): ubicación precisa solo al tocar «Iniciar ruta»; si se niega se navega con la aproximada y se avisa. Porqué: lo eligió Diego; la matriz de permisos sigue pidiendo la aproximada en todo lo demás.
- Decisión: fuera del trazo (> 50 m) se recalcula como mucho cada 30 s. Porqué: la API deja 60 rutas por hora por persona.
- A recordar: staging da `fuente: estimada` (sin llave de ORS): línea punteada, sin pasos. En el emulador recién encendido la red no da ubicación: `adb shell appops set 2000 android:mock_location allow` y `cmd location providers add-test-provider network` + `set-test-provider-location`; el GPS se mueve con `adb emu geo fix <lng> <lat>`.
- A recordar: la aproximada de Android mueve el punto cientos de metros; para probar la llegada hace falta la precisa.
- A evitar: navegar desde el callback de un permiso: `navigateFrom` lo ignora porque la pantalla aún no está al frente. Esperar con `lifecycle.withResumed` (`rememberStartNavigation`).
- A evitar: dar por hecho un encuadre del mapa antes de tener ruta; marcarlo solo cuando de verdad encuadró (`DirectionsMap.frame`).
- A recordar: en un teléfono real la llegada se prueba con el proveedor de prueba de adb (`appops set com.android.shell android:mock_location allow` y `cmd location providers add-test-provider gps|network|fused` + `set-test-provider-location`); al terminar, `remove-test-provider` y `mock_location deny`.

## nv-68 pago del anticipo (2026-12-01)
- Estado: 35_Pasarela y 36_PagoError en `PaymentRoute(reservationId)` con la PaymentSheet de Stripe; Reservar abre la pasarela si la reserva quedó apartada con anticipo; 26_DetReserva con «Pagar anticipo» y «Anticipo pagado». Compuertas locales verdes. **Sin prueba en teléfono** (`docs/pruebas-telefono.md` #46): falta la llave `pk_test_` en `local.properties` y un negocio QA de staging con cobros de Stripe Connect activos. No cuenta en `docs/avance.md`.
- Decisión: Stripe `com.stripe:paymentsheet` 23.26.0 como excepción E-08 (MIT), pendiente de firma de Osmar. Porqué: la tarjeta la captura el SDK y la app queda en PCI SAQ A; `paymentsheet` en vez de `stripe-android` para no traer Financial Connections ni Identity. Se eligió una versión de tres semanas, no la 24.0.0 del día anterior.
- Decisión: `STRIPE_PUBLISHABLE_KEY` de `local.properties` o `WHEREVER_STRIPE_PUBLISHABLE_KEY`; el build falla con cualquier valor que no sea `pk_test_…`, y vacía la pasarela dice que el pago no está disponible. Porqué: la CI compila sin llave y `pk_live` necesita su propia revisión.
- Decisión: un `Idempotency-Key` nuevo por intento («Pagar» y «Reintentar»); tras cerrar la hoja con éxito, `GET /pagos/{id}/estado` cada 2 s hasta 10 veces y luego «Tu pago se está procesando». Un 409 se resuelve leyendo la reserva (`ya_pagada` vs. `estado_no_permite`), sin tocar `AppError` (spec D-68a…f).
- A recordar: en el backend la reserva apartada es `bloqueada` y los estados del pago son `requiere_pago`, `procesando`, `aprobado`, `rechazado`, `reembolsado_parcial`, `reembolsado` (`internal/pagos/model.go`). `ReservaResponse` no trae el pago: «Anticipo pagado» se deduce del estado de la reserva.
- A evitar: el `client_secret` en el estado de la pantalla, en una ruta o en un `toString()`: va solo en el evento que abre la hoja y `SourceSecurityTest` lista los archivos que lo leen.

## 38_CambiarHora (2026-12-02, Jorge)
- Estado: `feat/nv-27-cambiar-hora`: hoja con día, turnos reales sin la hora actual, política y «Confirmar cambio». Probada en el Xiaomi contra staging (#45) sin confirmar. 152/162 = 93,8 % al fusionar.
- A recordar: en staging, Cafe Madero y Cafe Prueba QA piden anticipo: toda reserva nueva queda «Apartada» (`puede_cambiar: false`) hasta pagar. Sin la llave `pk_test_` de Stripe (la tiene Osmar, #114) no se puede probar cambio, `DetReserva · *` ni `NegCheckin · *` con anticipo.
- A recordar: QA D (correo `@example.com` sin verificar) no puede reservar (403 → «Verifica tu correo»); para reservar usar QA B.
- A evitar: confirmar cambios en W6N8PG de QA B: es la prueba de anticipo de otra persona.

## Evaluación de seguridad 90 % (2026-12-02, Jorge)
- Estado: `docs/evaluacion-profesor.md` actualizado: 22,5/25 = 90 % (pipeline 8/10, app 14,5/15), OWASP 9 Cumple y M7 Parcial, cobertura 82,43 %, MobSF 46/100 sobre el APK de depuración.
- Hallazgo: la protección de `main` no está aplicada (`protected: false`, 0 rulesets): `.github/rulesets/main.json` solo es un archivo. Lo tiene que cargar la cuenta administradora `WhereverApp2026`. Por eso se pudo fusionar #115 con `gates` en rojo.
- A evitar: dar un control por hecho porque su archivo existe en el repo; verificarlo con `gh api` contra GitHub.
- A recordar: MobSF corre en su propio job `mast` (después de `gates`, advisory): dentro de `gates` el runner lo cancelaba y dejaba el job en rojo (#114, #117).

## Anticipo por persona en 55_NegHoras (2026-12-01, Borre)
- Estado: nv-66 probado en el teléfono contra staging. $30 por persona en Horas y cupo → reserva de Borre para 2 con anticipo de $60 → check-in «Pago pendiente · Anticipo por cobrar $60» (`NegCheckin · Familia Ortega`) → 153/162 al fusionar. Las 3 variantes «Pagado» ya se pueden probar con el pago de nv-68 (#114).
- Decisión: D-66a (el anticipo se edita en 55, fuera de Figma), D-66b (solo por persona, pasos de $10) y D-66c (la app en centavos; la API en pesos).
- A evitar: suponer centavos en todo el dinero de la API. `anticipo.valor` de `reservas-config` va en **pesos** (`CalcularAnticipo` multiplica × 100), aunque `monto_centavos` de la reserva sí va en centavos. Antes de mandar un monto, lee cómo lo usa el backend; la primera prueba cobró $3,000 por persona.
- A recordar: `escanear` responde 409 `codigo_ya_usado` a toda reserva no `confirmada` (también la `bloqueada` sin pagar); la app lo dice como «Este código ya se usó». Se arregla en nv-67, junto con las horas en UTC de 55.

## Negocios 27/27: pago del anticipo y check-in «Pagado» (2026-12-02, Borre)
- Estado: nv-67 probado en el teléfono contra staging junto con nv-66 y el pago de nv-68 (#114). Borre paga $60 con Stripe → el dueño ve «Pagado · Anticipo cobrado» y confirma la llegada; 55 muestra las horas locales y abre con el anticipo guardado (backend nv-96 resolvió #164 en staging). Negocios 27/27, 156/162 al fusionar #110 y nv-67.
- Decisión: D-67a (solo se confirma una reserva `confirmada`; el resto se explica en la pantalla) y D-67b (horas en `BUSINESS_ZONE`). nv-67 va apilado sobre nv-66 porque sus documentos de avance son acumulativos.
- A evitar: reemplazar la tarjeta con la respuesta de `escanear`, que no trae `cliente` (se perdía el nombre). Y numerar filas de `docs/pruebas-telefono.md` sin revisar `main`: otros PR usan los mismos números.
- A recordar: el cable USB se desconecta seguido; la depuración inalámbrica (`adb mdns services` + `adb connect IP:puerto`) es más estable. La llave `pk_test` de Stripe va solo en `local.properties` (`STRIPE_PUBLISHABLE_KEY`).

## Detalle de lugar 22/22: pago con Stripe en el teléfono (2026-12-02, Borre)
- Estado: prueba #46 hecha con Stripe en modo de prueba (éxito, rechazo, hoja cerrada y apartado vencido con 410) y #36 (restablecer con código) también. `main` queda en 160/162 al fusionar; con 15_Llegar y 18_Navegando (PR #119) queda en 162/162.
- A recordar: la PaymentSheet de Stripe avisa el rechazo dentro de la hoja y no la cierra; 36_PagoError solo aparece al cerrarla. El backend vence los apartados con un barrido cada 5 min, así que por unos minutos la reserva sigue «Apartada» aunque `pago` ya responda 410.

## nv-69 reservar todo un plan (2026-12-02)
- Estado: `feat/nv-69-reservar-plan`. 39_Plan (y `Plan · Paseo familiar`) con «Reservar el plan» solo para el dueño → `PlanBookingRoute(id, book = true)`: `POST /planes/{id}/reservas` con `Idempotency-Key` y `{}`, y resumen por parada (reservada, apartada con «Pagar anticipo» → pasarela de nv-68, ya reservada, sin cupo, fuera de horario, no acepta reservas o no se pudo). 45_GrupoChat tiene «Reservar» en el plan fijado, que abre el mismo resumen sin reservar. Compuertas locales verdes. **Sin prueba en teléfono** (`docs/pruebas-telefono.md` #49): no había teléfono conectado y staging estaba fuera de horario. No cuenta en `docs/avance.md`.
- Decisión: el dueño es quien recibe el plan sin `mi_permiso` (`Plan.isOwner`). Porqué: la API no manda el id del dueño; `mi_permiso` solo sale a los integrantes. La API también deja reservar a un integrante con `editar`, pero la spec lo limita al dueño.
- Decisión: el resultado se recuerda en memoria (repositorio singleton) y se pone al día con `GET /reservas?cuando=proximas`, cuyas reservas traen `plan_id` y `parada_id`. Porqué: la API no guarda el resultado de reservar el plan, y volver a mandar el `POST` para ver el resumen reservaría de verdad.
- Decisión: una parada `ya_reservada` conserva la reserva conocida de un intento anterior. Porqué: la API la manda sin `reserva`, y sin ella se perdía «Pagar anticipo» tras un reintento con llave nueva.
- Decisión: al abrir con `book = true` no se reserva si ya hay resumen; se muestra y se ofrece «Reservar lo que falta». Porqué: no repetir el `POST` al volver a la pantalla.
- A evitar: grabar las capturas de Roborazzi con `-Proborazzi.record=true` y subirlas todas: en Windows cambian casi todas por el suavizado del texto. Regresar con `git checkout` las que no tocó el cambio y correr `ScreenshotTest` sin grabar.
- A recordar: el JDK 17 de este equipo está en `D:\Android\jdk-17` (`JAVA_HOME` no está definido); el worktree necesita su propio `local.properties` con `sdk.dir`.
- A evitar (CI de #120): detekt solo corre en la CI y pide que el archivo se llame como su única declaración pública (`MatchingDeclarationName`) y no deja variables de bucle sin usar. Antes de subir, correr `./gradlew :app:detekt` con el JDK 17 de `D:\Android\jdk-17`.
- A recordar: `BusinessProfileRepositoryImplTest` («perfil junta míos y panel») falló una vez en local y pasó al repetirlo; es inestable, no es de nv-69.

## nv-70 entrar con Google (2026-12-02)
- Estado: `feat/nv-70-google`. «Continuar con Google» en 03_Login y 05_Registro abre «Sign in with Google» de Credential Manager y manda el `id_token` a `POST /auth/google`; la cuenta nueva completa fecha (18+) y términos en la hoja «Completa tu registro». Se quitó «llega pronto». Compuertas locales verdes, detekt incluido (JDK 17 en `D:\Android\jdk-17`). Probado en el Xiaomi contra staging (`docs/pruebas-telefono.md` #50): cancelar, cuenta nueva (422 → hoja → 201 → Gustos), menor de edad y cuenta existente (200). Sin probar: 409. No suma frames (03 y 05 ya contaban).
- Decisión: Credential Manager 1.6.0 + `googleid` 1.2.1 como excepción E-09, pendiente de firma de Osmar. Porqué: es la vía actual de Google para el `id_token` (Google Sign-In clásico está obsoleto) y no agrega permisos al manifiesto.
- Decisión: un `GoogleSignInViewModel` para el bloque compartido, con el `id_token` en memoria hasta terminar el registro. Porqué: el mismo flujo en dos pantallas, y el token no puede ir en una ruta ni guardarse. Detalle en spec D-70a…f.
- Decisión: el ID de cliente es el **web** (`serverClientId`), no el de Android. Porqué: el backend valida `aud` = `GOOGLE_CLIENT_ID` (`internal/auth/google.go`); el cliente Android solo autoriza paquete + SHA-1.
- A recordar: staging ya tiene `GOOGLE_CLIENT_ID` (un token falso da 401, no 503). El 422 de cuenta nueva es `codigo: validacion` con `mensaje: registro_incompleto`; la API rechaza campos de más (400), así que los opcionales van null y `explicitNulls = false` los omite.
- A evitar: el heredoc con comillas simples en Bash falló con texto largo en español («unexpected EOF»); escribir el script a un archivo del scratchpad y correrlo con `python -I`.
- A recordar: sin cliente OAuth Android (paquete + SHA-1) en Google Cloud, «Sign in with Google» abre el selector, pero al elegir la cuenta Play Services da `UNREGISTERED_ON_API_CONSOLE` y la app recibe una **cancelación** (sin error visible). Diagnóstico: `adb logcat -d -v time | grep Auth.Api.Credentials`. El JSON `client_secret_…` de tipo `installed` es del cliente **Android** (no sirve como ID web). En Google Cloud hay un cliente Android por paquete: `com.wherever.mobile` y `com.wherever.mobile.qa`, con la SHA-1 del `debug.keystore` de este equipo; otro equipo necesita registrar su propia SHA-1.

## nv-72 canje de cupones en el mostrador (2026-12-02, Borre)
- Estado: `feat/nv-72-negocio-cupones-mostrador` implementada. 50_NegCheckin ofrece «Canjear como cupón» cuando el código de 6 caracteres no es de una reserva de hoy (D-72a); 53_NegCupones abre una hoja con las estadísticas de 30 días y «Borrar cupón» (D-72b). Verificado: `assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest` (1009, 0 fallos), `koverVerify` (82,45 %), `detekt` (JDK 17) y los scripts de puerta. UI instrumentada en el Samsung SM-A315G (Android 12) por USB: `CouponsContentTest` y `BusinessHomeContentTest`, 6/6 verdes; son pantallas de Negocios previas a nv-72 (la suite no tiene instrumentadas del canje ni de la hoja). Sin correr: Semgrep y OSV (sin Python local). **Falta la prueba manual en teléfono** (spec §6). No suma frames: 50 y 53 ya cuentan.
- Decisión: si el `DELETE` falla por otra versión (409 sin `con_canjes`), la hoja se cierra y la lista se recarga. Porqué: con la hoja abierta, el siguiente «Borrar» repetía el `If-Match` viejo y volvía a fallar.
- A recordar: `validar` **canjea en el acto** (suma el uso); nunca llamarlo para probar un código. El backend manda el 409 de borrar con canjes como `codigo: conflicto` y `mensaje` que empieza con `con_canjes:` (`internal/cupones/service.go`), y el 409 de `validar` como `{valido: false, motivo}`, sin el error estándar.
- A evitar: correr las compuertas de Gradle con Android Studio abierto en el mismo proyecto: dos veces se detuvo el daemon («stop command received») a mitad de la corrida.
- A recordar: en el equipo de Borre el JDK 17 está en `C:\Users\alexa\.jdks\temurin-17.0.21`; con él corre detekt (`JAVA_HOME` solo para esa tarea; el resto va con el JBR de Android Studio).

## nv-92 cuenta borrada al momento y autores anónimos (2026-12-02)
- Estado: `feat/nv-92-cuenta-borrada`, sigue al backend nv-104 (rama `nv-104-borrado-instantaneo`, aún sin desplegar en staging). EliminarCuenta acepta 204 sin cuerpo (→ Bienvenida, tokens y datos locales borrados) y 409 `reservas_futuras` («Ir a mi negocio» → `BusinessHomeRoute`). Se quitaron «Eliminación pendiente», `DeletionPendingRoute`, `cancelDeletion` y los textos de los 30 días. Autor anónimo («Usuario de Wherever» sin `id`) en 45_GrupoChat con `GenericAvatar`; ChatAmigo cierra el campo con un aviso si escribir da 404; 25_PerfilAmigo con 404 muestra «Persona no encontrada» sin reintentar. Compuertas locales verdes. **Sin prueba en teléfono** (`docs/pruebas-telefono.md` #52). No suma frames.
- Decisión: D-92a, `eliminar_en` se queda en el perfil y en Room solo como señal de «borrado en curso»: el arranque cierra la sesión local. Porqué: el backend aún lo manda y quitar la columna pedía una migración de Room sin ganancia.
- Decisión: D-92d, mensaje anónimo = sin `id` de autor, con nombre y no del sistema. Porqué: antes «sin `id`» significaba «mío y pendiente»; con el autor anónimo, los mensajes de una cuenta borrada se habrían dibujado como propios.
- A evitar: dar por obligatorio el `id` de una persona en un DTO de autor. El backend lo omite en cuentas borradas, y un campo obligatorio que falta tira la página entera (antes de nv-92, el chat de grupo no se leía).
- A recordar: el 409 de la API es `{codigo: "conflicto", mensaje: "<código del módulo>"}`; el código específico (`reservas_futuras`) llega en `AppError.apiMessage`.
- A recordar: `ApiDoc` lee los ejemplos de `docs/contexto_api_sprint1.md`; si el backend cambia un contrato, se actualiza ese documento junto con las pruebas Data.

## nv-93 mensajes con amigos a un toque (2026-12-02)
- Estado: `feat/nv-93-mensajes-acceso`. Botón de mensajes junto a la campana de 10_Inicio con la suma de `no_leidos` → «Mensajes» (`MessagesRoute`, `GET /conversaciones`) → ChatAmigo; burbuja «Enviar mensaje» en cada amigo de 24_Amigos. Antes el chat solo se abría desde el perfil (4 toques).
- Decisión (Osmar, D-93a): el acceso va en Inicio y en Amigos, no como pestaña de 44_MisGrupos. Porqué: un toque desde que se abre la app y el número de no leídos a la vista. nv-87 se queda solo con las opciones de un mensaje (118).
- Decisión: el contador sale de `GET /conversaciones` (no hay ruta de solo el número) y se pide al volver a Inicio, sin sondeo. Porqué: cuida la cuota del backend; hasta 100 conversaciones por respuesta.
- Decisión: la conversación con `otro: null` no abre nada ni enseña su último mensaje. Porqué: ChatAmigo se abre por persona (`POST /conversaciones`) y sin `otherId` los mensajes de la otra persona se verían como míos (lo corrige nv-92 en el chat).
- Decisión: con nv-92 fusionada, una cuenta borrada llega como `otro{nombre: "Usuario de Wherever"}` sin `id` ni foto; en «Mensajes» se ve con ese nombre, `GenericAvatar`, sin vista previa y sin abrir nada. Porqué: lo mismo que el chat y el perfil de nv-92.

## nv-94 iniciar el plan completo (2026-12-02)
- Estado: `feat/nv-94-iniciar-plan`. 39_Plan tiene «Iniciar plan» → «Tu recorrido» (`PlanTripRoute`): un mapa con todos los tramos (tú → 1 → 2 → …), total y por tramo, pestañas A pie / Coche / Bus y Empezar → 18_Navegando en modo plan (`PlanNavigateRoute(trip = true)`): «Parada N de M», «Siguiente parada» y, al llegar a la última, «Terminar plan». Decisiones D-94a a D-94d aprobadas por Osmar el 2026-12-02. **Sin prueba en teléfono** (`docs/pruebas-telefono.md` #53).
- Decisión: los tramos se piden uno por par y a la vez (`DirectionsRepository.trip`). Porqué: `GET /geo/ruta` solo acepta `desde` y `hasta` (backend nv-102/nv-103); con 4 paradas como máximo son 4 consultas de las 60 por hora. Solo se pide el modo elegido; si un tramo falla, error y Reintentar (no se dibuja un recorrido a medias).
- Decisión: el modo plan reusa 18_Navegando (`trip` en la ruta), no una pantalla nueva. 26_CheckinOk avisa con `TRIP_ADVANCE_KEY` en el `SavedStateHandle` de la entrada anterior al tocar «Ir a la siguiente parada»; volver sin registrar deja la misma parada. Porqué: la llegada de nv-30 se usa también desde 39_Plan, donde la llave no hace nada.
- A recordar: 18 descarta la ruta que llega cuando ya se pasó a otra parada y no repite la consulta mientras una sigue en camino (`pending`).

## nv-25 «Nuevo grupo» e «Invitar amigos» con grupo existente (2026-12-02, Diego)
- Estado: `fix/nv-25-nuevo-grupo`. «Nuevo grupo» de 44_MisGrupos abre 43_CrearGrupo con el paso «¿Para qué plan es el grupo?»; 43 busca el grupo del plan antes de crear (D-25g). Probado en el Samsung SM-A346M con la cuenta de Diego (`docs/pruebas-telefono.md` #54).
- Decisión: invitar al grupo que ya tiene el plan en lugar de crear otro. Porqué: la API deja un grupo por plan (409) y solo el dueño lo crea; antes «Invitar amigos» fallaba en cuanto el plan tenía grupo.
- Decisión (D-25h): «Invitar amigos» de 39_Plan es invitar al plan (sin nombre de grupo) y sin amigos va directo a Agregar amigos. Porqué: lo pidió Diego al probarlo; «Nuevo grupo» con «¿Quién va?» confundía desde el plan.
- A evitar: dejar un «mientras no exista X, lleva a Y» en la spec después de construir X: el atajo se quedó y «Nuevo grupo» parecía roto.

## nv-95 CI del PR en paralelo (2026-12-02)
- Estado: `ci/nv-95-ci-rapido`. `ci-pr.yml` pasa de un job en serie (~16–21 min, run 46999513388) a jobs paralelos `guardrails`, `build`, `lint`, `unit`, `ui` y `semgrep`, más el agregador `gates (constitución §8)` (check requerido, mismo nombre). Una corrida por PR (`pull_request` + `push` a `main`), caché de Gradle que solo escribe `main`, cambios solo de documentos sin jobs pesados y MobSF solo en `main`. Duración medida: en la descripción del PR.
- Decisión: D-95b, el orden de §8 se respeta dentro de cada job y en el reporte de `gates`, no entre jobs. Porqué: lo que protege la constitución es que todas pasen antes de fusionar; en serie un PR esperaba ~18 min y se juntaban PR en ramas de integración solo por eso. Excepción pendiente de firma de Osmar.
- Decisión: D-95e, MobSF advisory solo en `main` y a mano. Porqué: no bloqueaba nada y ocupaba un runner ~5 min en cada corrida.
- A evitar: agregar un job bloqueante sin ponerlo en `needs` y en el reporte de `gates`: el PR pasaría sin esperarlo.
- A evitar: renombrar el job `gates (constitución §8)`: el ruleset de `main` exige ese nombre exacto y el PR quedaría esperando un check que nunca llega.
- A recordar: la caché de Gradle de un job nuevo se escribe en el primer `push` a `main`; antes de eso los PR solo leen las entradas comunes (dependencias, wrapper), así que la primera medición es en frío.

## nv-89 buscar por significado (2026-12-02)
- Estado: 120 con `GET /lugares/semantica`, entrada desde 19_Buscar y `notice` de la fuente por reglas. Falta el teléfono.
- Decisión: D-89a, la tarjeta muestra afinidad. Porqué: la API no manda descripción ni la razón de cada resultado.
- A evitar: dejar el aviso de la búsqueda anterior al empezar otra (`search()` limpia `notice`).
- Compuertas: 1007 pruebas JVM, 0 fallos; cobertura 82,56 %; lint, ktlint y detekt sin errores. Sin cotejar con el canvas de diseño (respondió 403).

## nv-88 administrar grupo (2026-12-02)
- Estado: 119 para el organizador, con `DELETE /grupos/{id}` e `If-Match`. Al eliminar se borran los mensajes del grupo en Room. Falta el teléfono.
- Decisión: 119 reutiliza `GroupDetailViewModel`. Porqué: renombrar y quitar ya vivían ahí.
- A recordar: el 409 de saldos trae un mensaje que empieza con `saldos_pendientes`; se compara con `startsWith`.
- Compuertas: 1081 pruebas JVM (sin capturas): 1080 verdes y una corregida después; ktlint y detekt sin errores; cobertura, lint e instrumentadas en la CI del PR. Sin cotejar con el canvas de diseño (respondió 403).

## nv-90 avisos por canal y teléfono (2026-12-02)
- Estado: 121 con las preferencias de la cuenta; los valores nuevos viven en memoria (`ProfileExtras`), sin tocar Room. Falta el teléfono.
- Decisión: «Teléfono registrado» depende de `buscable_por_telefono`. Porqué: la API solo guarda el HMAC y no informa si existe.
- Compuertas: 1081 pruebas JVM (sin capturas): 1080 verdes y una corregida después; ktlint y detekt sin errores; cobertura, lint e instrumentadas en la CI del PR. Sin cotejar con el canvas de diseño (respondió 403).

## nv-87 opciones de un mensaje (2026-12-02)
- Estado: hoja 118 en los dos chats. Falta el teléfono.
- Decisión: el mensaje de grupo borrado se queda en Room sin su texto. Porqué: la lista sigue mostrando «mensaje borrado» sin red y no guarda lo borrado.
- A evitar: un DTO para quitar la reacción. `ApiJson` usa `explicitNulls = false` y omitiría `emoji: null`; el cuerpo se arma con `buildJsonObject`.
- Compuertas: 1081 pruebas JVM (sin capturas): 1080 verdes y una corregida después; ktlint y detekt sin errores; cobertura, lint e instrumentadas en la CI del PR. Sin cotejar con el canvas de diseño (respondió 403).

## nv-85 menú del negocio (2026-12-02)
- Estado: 112, 113, 114 (solo lectura) y 115 (solo alta). 122, editar, apagar y borrar esperan al backend (D-85a). Falta el teléfono.
- Decisión: 114 lee el menú público. Porqué: el dueño no tiene una lectura propia en la API.
- Decisión: el precio del menú pasa de entero a decimal. Porqué: la ficha redondeaba los centavos.
- A recordar: `imagen_id` solo acepta imágenes publicadas; una en revisión da 422.
- Compuertas: 1081 pruebas JVM (sin capturas): 1080 verdes y una corregida después; ktlint y detekt sin errores; cobertura, lint e instrumentadas en la CI del PR. Sin cotejar con el canvas de diseño (respondió 403).

## nv-86 eventos del negocio (2026-12-02)
- Estado: detalle desde Inicio, 116 con los próximos publicados y 117 (crear, editar, cancelar y borrar). Borradores y pasados esperan al backend (D-86a). Falta el teléfono.
- Decisión: 117 limita la fecha a 30 días y no guarda borradores. Porqué: `GET /eventos` no los listaría y el dueño los perdería.
- A recordar: sin la guardia de IA, la API deja todo evento `en_revision`; 116 lo avisa al volver.
- Compuertas: 1081 pruebas JVM (sin capturas): 1080 verdes y una corregida después; ktlint y detekt sin errores; cobertura, lint e instrumentadas en la CI del PR. Sin cotejar con el canvas de diseño (respondió 403).

## nv-71 rol de comerciante y «Registrar llegada» (2026-12-02, Borre)
- Estado: `feat/nv-71-correcciones-rol-checkin` implementada. Sin el rol `comerciante` en el token, `enterBusinessMode()` y `mine()` no llaman a la API (D-71b). «Registrar llegada» aparece en 26_DetReserva y en 33_Detalle el día de una reserva `pendiente` o `confirmada` (D-71a, D-71c) y abre `ArrivalRoute` sin plan. Verificado: `ktlintCheck`, `lintDebug`, `testDebugUnitTest` (1020, 0 fallos) y `koverVerifyDebug`. Probado en el Samsung el 2026-12-02 (#55): sin 403 con Borre, «Registrar llegada» en la reserva y en la ficha, y sin 405 de privacidad.
- Decisión: el rol se lee del claim `roles` del access token (`TokenSessionRoles`), sin guardarlo aparte. Porqué: la spec pide decidir con el token; el backend ya firma `roles` (`middleware.Claims`) y la respuesta de login no se guardaba.
- A recordar: `GET /reservas?cuando=proximas` solo trae las de hora futura (`fecha_hora >= ahora`); una de hoy que ya pasó de hora está en `pasadas`. Para «hoy» hay que mirar las dos.
- A recordar: en este equipo (Windows) `hiltJavaCompileDebugUnitTest` falla desde #120 con «@HiltAndroidApp base class must extend Application». La CI (Linux) pasa. Solución local: `-I %USERPROFILE%\.gradle\hilt-no-aggregating.init.gradle` (desactiva `enableAggregatingTask`). No es el JDK ni la caché.
## nv-96 ubicación del alta: número, errores con campo y autollenado (2026-12-02, Borre)
- Estado: `fix/nv-96-ubicacion-alta` implementada. 44_NegUbic siempre fallaba con «Datos inválidos»: la API exige `calle` y `numero` aparte (1 a 80 caracteres cada uno, `validateAddress` en `internal/negocios/import.go`) y la app mandaba «Calle y número» entero como `calle`. Ahora se separa al guardar (D-96a), el aviso dice el campo (D-96b) y «Estoy en mi negocio» llena los campos vacíos con `Geocoder` (D-96c). Verificado: `ktlintCheck`, `lintDebug`, `testDebugUnitTest` (1028, 0 fallos) y `koverVerifyDebug`. Probado en el Samsung el 2026-12-02 (#56): `alta/2` 200 tras volver a iniciar sesión.
- Decisión: un solo campo «Calle y número», como Figma; el número es el último bloque con dígitos o «S/N». Porqué: no cambia el diseño y cubre «Juárez 12», «#39», «No. 120» y «S/N».
- A recordar: el 422 del alta trae `campos[{campo, mensaje}]`; `estado_republica` es el nombre del campo del estado en los errores (en el cuerpo es `estado`).
- A evitar: `-Proborazzi.record=true` regraba todas las capturas que difieren por fuentes del equipo; restaurar con `git checkout` las que no son de la pantalla cambiada.

## nv-97 verificar el correo al registrarse y cuenta borrada en los chats (2026-12-02)
- Estado: `feat/nv-97-verificar-correo-cuenta-borrada`. 05_Registro con correo → 04_RevisaCorreo (`CheckEmailRoute(email, onboarding = true)`) → Gustos; «Verificar correo» en Datos personales y en Reservar con 403 `correo_no_verificado`. Chat de grupo: la primera página reemplaza lo enviado en Room. ChatAmigo: cuenta borrada con avatar genérico, campo cerrado y sus mensajes vaciados del lado de la otra persona. Compuertas locales verdes. **Sin pruebas nuevas ni reproducción en staging, por pedido de Osmar**; prueba en teléfono #56 abierta.
- Decisión: D-97a, 04_RevisaCorreo entre Registro y Gustos con «Hacerlo después» (la maqueta va de 05 a Gustos y 04 no tiene esa salida). Porqué: el correo puede tardar y el backend solo exige verificar para reservar. Pendiente de validar con Osmar.
- Decisión: D-97b, `GroupMessageDao.replaceSent` en el refresco. Porqué: la API no manda el id de una cuenta borrada y no hay forma de encontrar sus mensajes viejos en Room.
- A evitar: tratar «sin `autor_id`» como mío en ChatAmigo. El backend (`PurgeAuthor`) vacía los mensajes de una cuenta borrada y les quita el autor; solo un pendiente o fallido local es mío sin autor.
- A recordar: `WhereverNavHost` está en el límite de complejidad de detekt (15); un destino con lógica propia va en una función `NavGraphBuilder.x()` aparte.

## Push fuera de la app (2026-12-02, #132)
- Estado: canal `alertas` con importancia alta en lugar de `general`, y cada tipo de aviso abre su pantalla. En el Xiaomi el aviso salta con la app en segundo plano. Con el proceso muerto se probó el APK anterior y también llegó.
- A recordar: en la Wi-Fi de la prueba la conexión del teléfono con FCM se quedaba muda y la push esperaba a que se reconectara (de 1 a 11 minutos). Antes de buscar el fallo en la app, mirar `dumpsys activity service com.google.android.gms/.gcm.GcmService`.
- A recordar: la variante `.qa` no está registrada en Firebase y no recibe push.
- Pendiente del backend: no hay tipo de aviso para «lugar favorito abierto»; los mensajes se agrupan (uno cada 5 min por grupo y cada 10 min por chat directo).

## nv-98 ubicación precisa y municipio en el alta (2026-12-03, Borre)
- Estado: `fix/nv-98-ubicacion-precisa-alta`. «Estoy en mi negocio» pide precisa y aproximada, toma GPS reciente (≤2 min) o espera 20 s; si no, la red como aproximada con aviso. La tarjeta muestra ±m, no coordenadas. Cada toque reemplaza la dirección. Probado en el Samsung (`docs/pruebas-telefono.md` #64).
- Decisión: D-98b, la red nunca cuenta como precisa. Porqué: en la prueba la red (Wi-Fi) decía ±17 m y estaba a más de 10 km del teléfono; el módem estaba mal ubicado en la base de Google.
- Decisión: D-98e, municipio solo de `subAdminArea`; sin él, vacío. Porqué: en México `locality` es la localidad; Google devolvió «San Marcos» (localidad) sin municipio y Maps muestra lo mismo. Un campo vacío obliga a revisarlo.
- Decisión: D-98f, reemplazar todo en cada toque (decidido por Borre). Lo que Google no trae se conserva.
- A evitar: nombrar `Geocoder.GeocodeListener` en una lambda o tipo compartido: en Android 12 o anterior la clase no existe y la app se cierra (`IllegalAccessError`). Va solo dentro de una función `@RequiresApi(33)`. Las pruebas JVM no lo detectan: probar en un teléfono con Android < 13.
- A recordar: `docs/pruebas-telefono.md` tenía dos filas #56 (nv-96 y nv-97); nv-97 pasó a #57.

## CodeQL 4.39.5 y grupo de Dependabot (2026-12-03, Borre)
- Estado: `init` y `analyze` de `github/codeql-action` suben juntos a v4.39.5 (`915412ff…`, verificado contra la etiqueta). Reemplaza los PR #136 y #137 de Dependabot, que se cierran.
- A evitar: fusionar por separado los PR de Dependabot de `codeql-action/init` y `/analyze`: CodeQL exige la misma versión en todos sus pasos («Loaded a configuration file for version '4.39.2', but running version '4.39.5'») y cada uno falla solo. Por eso `dependabot.yml` los agrupa en `codeql-action`.

## Plan a mano: lugar cerrado sin nombre (2026-12-04, Diego)
- Estado: al crear un plan a mano con un lugar cerrado a la hora de llegada, `POST /planes` responde 422 «parada <id>: cerrado», pero el id es el de la parada recién creada y no el del negocio. Antes la app mostraba el texto crudo («Parada 6b12…: cerrado»). Ahora, con una sola parada, usa su nombre; con varias, sale «Uno de los lugares está cerrado a esa hora…». Lo mismo para `no_cabe`, `duracion`, `precio` y `negocio_no_disponible` (`StopErrorText.kt`, `StopErrorTextTest`).
- Visto en la prueba del Samsung SM-A346M con la cuenta de Diego. «Armar un plan con IA» lejos de Tula da 422 «no hay lugares abiertos y compatibles cerca»: es de staging (casi todos los negocios están en Tula), no de la app.
- A evitar: suponer que el id de un error de parada es el del negocio. En `POST /planes` es el de la parada nueva.

## nv-82 Vaca: mis deudas y editar o borrar gastos (2026-12-04, Diego)
- Estado: «Mis cuentas» (`MyDebtsRoute`, entrada en 44_MisGrupos) con pendientes o pagadas, totales «Debes» y «Te deben», y cada deuda abre la vaca del grupo. 45_AgregarGasto edita con `expenseId` (`PATCH` con `If-Match`) y borra con confirmación; las filas de 28_Vaca solo se tocan si eres quien capturó el gasto o el organizador. Teléfono pendiente (`docs/pruebas-telefono.md` #65).
- Decisión: el 409 «deudas_pagadas: …» se reconoce por el prefijo del mensaje (`AppError.needsPaidConfirmation()`), igual que `saldos_pendientes` en 46_Grupo: `AppError.Conflict` no trae el código. Otro 409 = versión vieja: avisa y recarga el gasto.
- Decisión: el nombre del grupo en «Mis cuentas» sale de la primera página de `GET /grupos`; si no está, dice «Grupo». La API de deudas no trae el nombre.
- A evitar: listas no nulas en DTO sin valor nulo: staging manda `montos_personalizados: null` en partes iguales y `ApiJson` no usa `coerceInputValues`, así que la lectura truena. Van como `List<…>? = null` y `.orEmpty()` al mapear.
- A recordar: `ConnectionIntegrationTest` (certificado no confiable) volvió a fallar en la corrida completa y pasa sola: es el problema de orden con Conscrypt ya anotado arriba.

## nv-83 recuerdo del plan y editar o borrar momentos y postales (2026-12-04, Diego)
- Estado: 39_Plan de un plan que ya pasó ofrece «Crear recuerdo» («Actualizar recuerdo» si ya existe) y abre Recuerdos en «Por plan» (`AlbumRoute(byPlan = true)`); 74_RecPlan borra el recuerdo con confirmación; 17_PostDetalle propio edita el texto del momento o lo borra; 75_PostalVer edita el texto. Teléfono pendiente (`docs/pruebas-telefono.md` #66).
- Decisión: «plan pasado» en la app = la última parada más su estancia ya pasó (sin paradas, el día siguiente a la fecha). El backend decide al final: un plan que no ha pasado da 422 y la app muestra el error.
- Decisión (D-83a, propuesta para Osmar): la postal no cambia de estilo después de creada; la app no guarda la foto original y redibujar sobre la publicada pondría dos marcos.
- A recordar: `AlbumRoute` pasó de `data object` a `data class AlbumRoute(val byPlan: Boolean = false)`: se navega con `AlbumRoute()`.
- A recordar: el momento de QA A «Prueba nv-83» se creó en staging para la prueba en teléfono y se borró desde la app el 2026-12-04.

## nv-84 autocompletar, 31_Filtros con conteo, borrar vistos y buscar en favoritos (2026-12-04, Diego)
- Estado: 19_Buscar (Lugares) sugiere lugares con `GET /lugares/autocompletar` 300 ms después de la última tecla, arriba de los resultados (desde D-84d, aunque también estén en ellos). Explorar tiene la pastilla «Filtros» que abre 31_Filtros (hoja nueva) con «Ver N lugares» de `GET /lugares/conteo`; «Borrar vistos» (`DELETE /lugares/recientes`) junto a «Vistos recientemente»; 35_Favoritos busca con `GET /favoritos/buscar`. Teléfono pendiente (`docs/pruebas-telefono.md` #68).
- Decisión: D-84a, «Borrar vistos» va en Explorar porque ahí están los vistos; 19_Buscar solo tiene búsquedas recientes.
- Decisión: D-84b, la hoja arma un borrador que no toca la lista hasta «Ver N lugares»; las pastillas rápidas siguen aplicando al momento. El cupón es de nv-79.
- Decisión: D-84c, con texto escrito no se cuenta: la lista viene de `/lugares/buscar` y el número no coincidiría.
- A evitar: mandar `orden`, `cursor` o `limite` a `GET /lugares/conteo`: responde 400.
- A recordar: `docs/pruebas-telefono.md` #67 lo usa la fila de nv-72 que está en las notas locales de Diego sin subir; nv-84 tomó #68.

## nv-73 negocio: cupo por hora, cobros, documentos e insignia del Sello (2026-12-04, Diego)
- Estado: 55_NegHoras tiene «Lugares por hora» (`GET`/`PUT /negocios/{id}/cupo` con `If-Match`); 57 abre «Cobros» (`BusinessChargesDestination`) con periodo, estado, totales y «Ver más cobros»; 58_NegPerfil muestra «Documentos» (solo metadatos); 51 con Sello ofrece «Descargar insignia» (SVG a Descargas). Todo en `BusinessOpsRepository`. Teléfono pendiente (`docs/pruebas-telefono.md` #69).
- Decisión: D-73a, la tabla edita el día de la semana de la fecha elegida arriba; se manda la lista completa de horas que difieren del cupo general (el `PUT` reemplaza todo).
- Decisión: D-73b, los cobros van en pantalla aparte desde 57; 57 ya tiene saldo y depósitos.
- Decisión: D-73c, la insignia usa `ReportSaver` (MediaStore, Descargas) en vez del selector de archivos que decía la spec: sin permisos y con el mismo camino que el PDF de 56. `ReportSaver.save` ahora recibe el tipo MIME.
- A recordar: el negocio de QA no tiene Sello, así que en staging la insignia da 404 («Tu negocio aún no tiene el Sello de Excelencia»); el botón solo sale con Sello.

## Hallazgos del teléfono de nv-83 y nv-84 (2026-12-04, Diego)
- Estado: probadas en el Samsung (`docs/pruebas-telefono.md` #65, #66, #68 y #69 con nv-82 y nv-73). Corregido: el texto rechazado (moderación) muestra el motivo en el diálogo de editar del momento y de la postal (D-83b); el momento propio dice «Compartiste un momento» / «Estuviste aquí»; las sugerencias de búsqueda ya no se quitan si están en los resultados (D-84d).
- Pendiente del backend: abrir el momento propio desde Perfil → Publicaciones (la postal no trae `momento_id` y `GET /personas/{id}/momentos` da 404 con la cuenta propia).
- A evitar: mostrar un 422 al editar con `toUiText()` (sale «Datos inválidos»); usar `fieldErrors()[campo] ?: toUiText()` y dejar el diálogo abierto.
- A recordar: la moderación de texto de staging no es estable: el mismo texto a veces pasa y a veces da 422 con `campos[texto]`.
- Visto de paso: los criterios del Sello (nv-36) muestran las claves de la API sin traducir.

## nv-74 planes de amigos: me gusta, comentarios y «Ya no voy» (2026-12-04, Diego)
- Estado: 29_PlanAmigo y 39_Plan tienen me gusta, comentarios y 13_Reacciones con los componentes de 17_PostDetalle; 29_PlanAmigo cambia «Me apunto» por «Ya no voy» (con confirmación) si ya voy; Inicio pagina los planes de amigos («Ver más planes») y la publicación cuenta me gusta y comentarios. La lista y abrir el plan desde un momento ya los hacía nv-17. Probada en el teléfono el 2026-12-05 (`docs/pruebas-telefono.md` #70).
- Decisión: `MomentSocialApi` usa `{tipo}/{id}/…` con `tipo` = `momentos` o `planes`; `SocialViewModel` es la base y `MomentSocialViewModel` y `PlanSocialViewModel` solo eligen el tipo. Porqué: el backend dice que las rutas de planes son «como el de momentos».
- Decisión: D-74a, si di me gusta o voy se lee de `reacciones?pestana=todos` (`relacion: yo`), porque `GET /planes/{id}` no lo trae. D-74b, «Ya no voy» solo en 29_PlanAmigo.
- A recordar: el plan desechable «Prueba nv-74 (desechable)» de QA B (`6b131808a14f36976b54db08`) tiene un me gusta y un comentario de QA A; borrarlo (`DELETE /planes/{id}` con `If-Match`) después de la prueba en teléfono.
- Decisión: `ArchitectureTest` acepta una base abstracta de ViewModel sin `@HiltViewModel` (termina en `ViewModel` y vive en `ui`) y ahora también revisa a las hijas de esas bases. Porqué: Hilt no inyecta clases abstractas; lo piden las concretas.
- A recordar: el fake social de pruebas pasó a `testing/FakeMomentSocial.kt` (con `comment()`); las llamadas de planes llevan `plan:` delante.

## nv-99 publicar el negocio y consentimiento que se puede desmarcar (2026-12-03, Borre)
- Estado: `feat/nv-99-publicar-consentimiento`. «Publicar mi negocio» llama a `POST /negocios/{id}/publicar` (el backend retiró `enviar-revision` en su nv-105 y daba 404 «Recurso no encontrado»); 47_NegListo dice «¡Tu negocio ya está publicado!». La casilla de consentimiento de 46 es local hasta el primer documento. Verificado: `assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest` (1128, 0 fallos), `koverVerify` (82,62 %), `detekt` (JDK 17) y los scripts de puerta. Probado en el Samsung SM-A315G el 2026-12-04 (`docs/pruebas-telefono.md` #71): la casilla se desmarca antes de subir y se bloquea después, y «Publicar mi negocio» abre 47 publicado.
- Decisión: D-99a, publicar al momento como el backend (sin revisión de un administrador); en revisión y rechazado se quedan para negocios de antes. D-99b, el consentimiento `datos_negocio` se registra al subir el primer documento, no al marcar la casilla. Porqué: la API solo agrega consentimientos y no deja retirarlos; así el dueño puede cambiar de opinión antes de entregar nada.
- Decisión: D-99c, se quitó «Puedo retirarlo en Privacidad» del texto de la casilla. Porqué: ni la pantalla de Privacidad ni `PATCH /usuarios/yo/privacidad` tienen `datos_negocio`. Retirarlo se pide aparte al backend.
- A evitar: dar por buena una ruta de la app sin revisar `docs/endpoints.md` del backend: `enviar-revision` desapareció sin aviso y la app solo mostraba «Recurso no encontrado».

## 47_PuntoMedio: hora por defecto con segundos (2026-12-04, Jorge)
- Hallazgo (revisión de `main`): sin punto ni paradas, «Usar este punto» mandaba las 19:00 del día del plan con `OffsetDateTime.toString()` («…T19:00-06:00», sin segundos) y la API respondía 422. Era el pendiente anotado en nv-60.
- Decisión: `DateTimeFormatter` `yyyy-MM-dd'T'HH:mm:ssXXX`, como en `BusinessHomeRepositoryImpl`; prueba en `MeetingPointViewModelTest`.
- A recordar: en este equipo, si `D:` no está montado no hay JDK 17 y detekt no corre en local; las pruebas y el lint sí corren con el JBR 25 de Android Studio (20 min en frío).

## nv-75 invitar a un plan, compartir y unirse por enlace (2026-12-04, Diego)
- Estado: `feat/nv-75-invitar-compartir`. InvitarPlan usa `POST /planes/{id}/invitaciones` (una llamada en vez de buscar el grupo en `GET /grupos`); el icono Compartir de 39_Plan abre 42_Compartir con el enlace, Copiar, Compartir y «Dejar de compartir» (`DELETE /planes/{id}/compartir`); `SharedPlanRoute` muestra la vista pública (`POST /planes/compartidos`) y «Unirme al plan» (`POST /grupos/unirse`) abre 45_GrupoChat. Contrato probado contra staging y recorrido en el teléfono el 2026-12-05, salvo InvitarPlan desde ChatAmigo (`docs/pruebas-telefono.md` #72). La build QA no abre el enlace https si `API_BASE_URL` de `local.properties` apunta a otro servidor: el host del enlace se fija al compilar.
- Decisión: D-75a, el enlace se crea al abrir la hoja la primera vez y se reusa mientras 39_Plan siga abierta. Porqué: crear otro revoca el anterior y la API no dice si ya hay uno. Un 404 al revocar cuenta como hecho.
- Decisión: D-75b, la app registra el host de `API_BASE_URL` con ruta exacta `/plan` y `wherever://plan`, con `autoVerify` en `false` (Android Lint lo exige explícito). Porqué: en staging el backend arma el enlace con el host de la API y esa página da 404; sin App Links verificados Android 12+ lo abre en el navegador salvo que se active «Abrir enlaces compatibles». Pedir `assetlinks.json` al backend cuando haya dominio propio.
- Decisión: D-75c, el enlace solo navega con sesión (como los push). D-75d, «Unirme» abre el chat también si ya era integrante, porque `grupos/unirse` lo devuelve igual.
- A evitar: repetir `configuredApiBaseUrl ?: stagingApiBaseUrl` en `build.gradle.kts`: `ConnectionSecurityTest` cuenta que aparezca exactamente dos veces (debug y release). El host del manifiesto usa `listOfNotNull(...).first()`.
- A recordar: el plan desechable de QA B (`6b131808a14f36976b54db08`) sirve también para la prueba #72; ya no tiene enlace activo (se revocó en la prueba del contrato). Borrarlo al terminar #70 y #72.

## nv-76 votaciones: crear y «Falta tu voto» (2026-12-05, Diego)
- Estado: `feat/nv-76-votaciones`. 48_Votar muestra «Proponer votación» al organizador → `CreateVoteRoute(id)`: parada, lugar actual + 1 o 2 alternativas (`GET .../alternativas`) y cierre con 4 chips → `POST /grupos/{id}/votaciones`. «Falta tu voto» (`GET /votaciones/pendientes`) va arriba de 11_InicioAmigos y abre 48_Votar. 48_Votar y el plan fijado de 45_GrupoChat se releen al volver. Contrato probado contra staging y recorrido en el teléfono el 2026-12-05 (`docs/pruebas-telefono.md` #73).
- Decisión: D-76a, el lugar actual va siempre como primera opción. Porqué: en empate gana la primera, así un empate o nadie votando deja la parada igual.
- Decisión: D-76b, el cierre se manda en UTC sin fracciones con el reloj inyectado; D-76c, la entrada vive en 48_Votar (46_Grupo ya lleva ahí); D-76d, 409/403/422 con su texto y el no organizador ni ve el formulario.
- A evitar: el ViewModel de Inicio crece con cada sección; «Falta tu voto» falla en silencio para no tapar el feed, como los planes de amigos.
- A recordar: en staging, crear una votación sin ser integrante da 404 (no 403). La votación de prueba del plan desechable de QA B quedó cerrada con la parada igual.

## nv-77 perfil de otra persona: momentos, planes, reseñas e insignias (2026-12-05, Diego)
- Estado: `feat/nv-77-perfil-persona`. 26_PerfilAmigo suma descripción, contadores, insignias destacadas (hoja con todas las ganadas) y pestañas Momentos, Planes y Reseñas con «Ver más» (`GET /personas/{id}/momentos|planes|resenas|insignias`). Vista contra staging y probada en el teléfono el 2026-12-05, con los casos privados (`docs/pruebas-telefono.md` #74).
- Decisión: D-77a, privado = los tres contadores en `null` (no se pide ninguna lista); `planes` o `resenas` en `null` = solo esa pestaña con candado. Porqué: la API no manda un campo «privado» y decide por la `actividad` de la persona, no por la amistad.
- Decisión: D-77b, insignias en hoja pedida una vez; D-77c, momento → 17_PostDetalle, plan → 29_PlanAmigo, reseña → ficha; D-77d, `PersonTabsViewModel` aparte del de acciones de amistad.
- A evitar: tratar `siguiente_cursor: ""` como cursor: la última página lo manda vacío y «Ver más» pediría lo mismo otra vez.

## nv-80 datos personales: cambiar el teléfono (2026-12-06, Diego)
- Estado: `feat/nv-80-telefono`. 84_DatosPers suma «Teléfono (opcional)» entre Correo y Ciudad; «Agregar/Cambiar teléfono» abre una hoja con lada (5 chips, México primero) y número → `PUT /usuarios/yo/telefono` en E.164. Contrato probado contra staging y en el teléfono el 2026-12-06 (`docs/pruebas-telefono.md` #75).
- Decisión: D-80a, la API solo guarda el HMAC y no devuelve el número: la fila dice si hay uno (`telefono_registrado` de `GET /usuarios/yo`, sin Room ni migración) y la hoja abre vacía. Porqué: no hay número que mostrar y guardar un booleano en Room pedía migración por nada.
- Decisión: D-80b, la app quita espacios, guiones, puntos y paréntesis y revisa E.164 antes de llamar; D-80c, `PhoneViewModel` aparte de `EditProfileViewModel`, con `AccountRepository`.
- A evitar: probar en staging «formatos inválidos» con espacios: la API los quita y el número queda guardado (así quedó QA A con el de la maqueta). No hay `DELETE`: un número puesto no se puede quitar, solo cambiar.

## nv-81 sin conexión: paquete del plan y sincronización (2026-12-06, Diego)
- Estado: `feat/nv-81-sin-conexion`. Al abrir 39_Plan con red, el plan de hoy o mañana baja `GET /planes/{id}/paquete-offline` (ETag/304) a Room v6 (`offline_package`, `pending_action`, `sync_state`, `MIGRATION_5_6`). Sin red, 39_Plan y 26_DetReserva leen el paquete con «Sin conexión. Datos guardados a las HH:mm.»; «Cambiar nombre» y «Quitar parada» se encolan y `SyncWorker` (WorkManager) los manda con `POST /sync/pendientes` y trae `GET /sync/cambios`. Falta la prueba en el teléfono (`docs/pruebas-telefono.md` #76).
- Decisión: D-81a, paquete solo de hoy o mañana en hora de México y solo lo que pinta la parada; D-81b, el paquete se usa solo con error de red o tiempo de espera y la reserva sin red solo se consulta. Porqué: es la ventana del backend (fuera da 422) y el paquete no trae política ni anticipo.
- Decisión: D-81c, solo se encolan renombrar y quitar parada (lo demás depende de búsquedas o del recálculo del servidor); D-81d, una acción por plan en cada lote con la versión que devolvió la anterior, conflicto marca también las que seguían; D-81e, `EntryPoint` de Hilt en vez de `hilt-work` (sin librería nueva).
- A evitar: ordenar la cola solo por hora: con el mismo milisegundo el orden salía al azar (por el UUID). `createdAt` ahora siempre crece. Y dentro de un `CoroutineWorker`, `Result` es el de WorkManager: importar el nuestro con alias.
- A evitar: dejar la pantalla con lo guardado después de sincronizar: el aviso dice «Ves la versión más reciente» y había que tocar «Reintentar». 39_Plan recarga sola cuando la cola baja. Probado en el teléfono el 2026-12-06 (#76); la lista de planes no se guarda, así que sin red solo se llega al plan si la lista ya estaba cargada.

## nv-78 lugar: amigos que fueron y galería de postales (2026-12-06, Diego)
- Estado: `feat/nv-78-lugar-amigos-postales`. 33_Detalle muestra bajo la cabecera «N amigos tienen un plan aquí» con hasta 3 avatares (`GET /lugares/{id}/amigos`) y, antes de las reseñas, una tira de 6 postales públicas con «Ver todas las postales» → `PlacePostcardsRoute` (cuadrícula de 2, 20 por página, `GET /lugares/{id}/postales`). Probado en el teléfono el 2026-12-06 (`docs/pruebas-telefono.md` #77) salvo la galería: ningún lugar de staging tiene postales públicas.
- Decisión: D-78a, `PlaceSocialRepository` y DTO propio con `autor` (el `PostcardDto` de memories es el de mis postales y no lo trae). D-78b, sin amigos, `degradado` o con error el bloque no aparece, y sin postales tampoco la tira. Porqué: son extras de la ficha y la spec pide que `degradado` no se note.
- A evitar: `SurfaceCard` solo trae margen vertical; un `Row` dentro necesita su propio margen horizontal o el primer avatar queda pegado al borde (se vio en el teléfono).
- A evitar: fiarse de `foto_url: null`: staging manda `""` sin foto y `nombre_usuario` vacío en cuentas viejas; se tratan como ausentes (D-78c). Y repetir nombres de ayudantes de prueba: `samplePostcard` ya existía en `MemoriesFakes`; el de lugares es `samplePlacePostcard`.

## nv-100 alta del negocio: renovar la sesión al volverse comerciante (2026-12-04, Borre)
- Estado: `feat/nv-100-renovar-token-comerciante`. Con `requiere_refresh: true` de `POST /negocios`, 43_NegRegistro renueva la sesión antes de abrir 44_NegUbic; sin esa renovación `PATCH /negocios/{id}/alta/2` daba 403 «Sin permiso para este recurso» hasta que el token caducaba solo (Issue #78, visto en el Xiaomi). Si la renovación falla, 43 avisa y «Continuar» reintenta solo la renovación, sin crear otro negocio. Probada el 2026-12-07 en el A31 con Borree (#79): `refresh` 200 a 0,8 s de `POST /negocios` y `alta/2` 200.
- Decisión: D-100a, `SessionRefresher` (`core/network`) guarda el candado y la lógica de renovar; lo usan el `TokenRefreshAuthenticator` (ante 401) y el alta (`SessionRenewer`). Porqué: la API rota el refresh y reusar uno rotado revoca todas las sesiones; dos candados podrían mandar dos refresh con el mismo token.
- Decisión: D-100b, se renueva tras `requiere_refresh`, no ante cualquier 403. Porqué: un 403 normal (otro dueño, cuenta bloqueada) no se arregla renovando.
- A evitar: guardar una bandera de la API sin usarla: `requiresRefresh` llegaba al borrador desde nv-34 y nadie la leía.

## nv-101 «Recibir reservaciones» y cupón que se canjea en el mostrador (2026-12-04, Borre)
- Estado: `fix/nv-101-reservas-switch-cupon`. Compuertas verdes el 2026-12-07 con `main` mezclado (1287 pruebas JVM, detekt con JDK 17). Probada en teléfono el 2026-12-07 (`docs/pruebas-telefono.md` #78). En 58_NegPerfil el switch «Recibir reservaciones» ya cambia: `PUT /negocios/{id}/reservas-config` responde solo `{reservas_config, version}` y la app esperaba el perfil completo («El servidor respondió algo inesperado» y luego 409). Desde 47_DetCupon, 55_Reservar avisa que el cupón se canjea con su código en el mostrador. En 26_DetReserva, «Llegada registrada» cuando el negocio confirma el código; el detalle se refresca cada 15 s el día de una reserva confirmada (la API no avisa por push). Los enlaces internos a Explorar cambian de pestaña: apilada dentro de Perfil, al volver a Perfil se abría Explorar. La pestaña Perfil abre siempre Perfil, no la última pantalla vista dentro (las otras pestañas restauran su pila).
- Decisión: D-101b, el cupón no se liga a la reservación; solo se registra con su código al llegar (decisión de Borre). Porqué: `POST /reservas` no tiene campo de cupón y el canje en 50_NegCheckin ya cuenta para el negocio.
- A evitar: tipar la respuesta de un `PUT` igual que el `GET` del mismo recurso sin revisar `docs/endpoints.md`: la API guardaba y la app decía que falló, así que cada toque dejaba la versión vieja.
- A evitar: `navigateFrom(e, ExploreRoute())` desde una pantalla de otra pestaña: con `saveState`/`restoreState` la pestaña guarda Explorar encima y ya no se puede volver a ella. A una pestaña se va con `openTab` (o `openExplore` con filtros).

## nv-79 cupones del cliente: guardar, quitar y cupones cerca (2026-12-04, Borre)
- Estado: `feat/nv-79-cupones-cliente`. Probada en el A31 el 2026-12-07 (`docs/pruebas-telefono.md` #80). 29_Cupones tiene «Cerca de ti» (`GET /cupones/cerca`, 5 km) con «Guardar» en cada boleto, y «Quitar» con «Deshacer» de 5 s antes del `DELETE /mis-cupones/{id}`. Verificado: `assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest` (1215), `koverVerify` (82,62 %), `detekt` (JDK 17) y los scripts de puerta. **Falta la prueba en teléfono** (spec §6).
- Decisión: D-79a, «Guardar» va en la tarjeta de «Cerca de ti» y no en 47_DetCupon. Porqué: ninguna pantalla abre un cupón público sin guardar (la ficha del lugar no muestra cupones). Se aparta de la spec original: falta el visto bueno de Osmar.
- Decisión: D-79b, «Deshacer» antes del `DELETE`, como Mis reseñas, porque la API no restaura; D-79c, «Cerca de ti» solo con el permiso de ubicación ya dado (29 no lo pide).
- A recordar: el 409 de `POST /cupones/{id}/guardar` llega como `codigo: conflicto` con `mensaje` `ya_guardado` o `agotado` (`internal/cupones/cartera.go`).
- A evitar: poner acciones junto a la vigencia en el boleto: con letra grande la vigencia quedaba en una columna de una letra. Van en su propia fila.
- A recordar: `PlanTripRepositoryTest > los tres tramos van a la vez y se unen en orden` falló una vez con `ClassCastException` (línea 59) y pasó 3 de 3 sola: es intermitente y no es de nv-79.
