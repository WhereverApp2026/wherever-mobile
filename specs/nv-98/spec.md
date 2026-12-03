# NV-98 — Alta del negocio: ubicación precisa y municipio correcto

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en teléfono de nv-96 (2026-12-02, Samsung SM-A315G, cuenta Borre, `main` en `02bef29`). **Origen: Figma (Boceto 2).** Frame: 44_NegUbic. Rama `fix/nv-98-ubicacion-precisa-alta`.

## 1. Objetivo

Que «Estoy en mi negocio» guarde el punto **real** del local y no uno desplazado hasta 2 km. Que la dirección que se llena sola ponga el municipio en «Municipio» y no una localidad.

## 2. Alcance / No-alcance

### Lo que se vio

- El paso pide solo `ACCESS_COARSE_LOCATION`. Con ese permiso Android desplaza la posición a propósito (hasta unos 2 km). En la prueba, el punto guardado quedó a unos 1.6 km de la última posición del sistema, que tenía precisión de unos 17 m. Con ese punto, las rutas y los tiempos de llegada de los clientes (`GET /geo/ruta`, nv-30) salen mal.
- **El teléfono estaba a más de 10 km del punto que reportaba el sistema.** Esa posición era reciente (unos 6 min) y venía del proveedor de **red** (Wi-Fi), que decía tener 17 m de precisión. El GPS no tenía ninguna posición. Pasa cuando la base de datos de Wi-Fi del sistema tiene mal ubicada una red, por ejemplo un módem que cambió de domicilio. La app no puede corregir al sistema, pero sí puede preferir el GPS y desconfiar de la red.
- La primera vez falló con «No pudimos obtener tu ubicación»: el teléfono no tenía ninguna posición guardada y la red no respondió en los 5 s que espera `freshLocation()`. Además, `current()` acepta una posición guardada de cualquier antigüedad.
- El autollenado puso «San Miguel Vindho» (una localidad) en «Municipio». `GeocoderAddressLookup` usa `locality ?: subAdminArea`. En México, `locality` trae el pueblo o la localidad y `subAdminArea` trae el municipio.
- Al volver a tocar «Estoy en mi negocio» no se corrige la dirección llenada con el punto anterior, porque `fillBlanks` solo llena campos vacíos (D-96c).

### Historias y criterios de aceptación

- [ ] Al tocar «Estoy en mi negocio» se piden juntas la ubicación precisa y la aproximada (`RequestMultiplePermissions`). En Android 12+ el dueño puede elegir «Aproximada» en el diálogo del sistema (D-98a).
- [ ] Con permiso preciso se pide una posición **nueva** al GPS. Se espera hasta 20 s mientras el botón dice «Buscando señal…». Una posición guardada solo se usa si es de GPS y tiene menos de 2 min. Si el GPS no responde, se usa la red, pero se trata como aproximada (D-98b).
- [ ] Si el dueño ya escribió la dirección, se busca su punto con `Geocoder.getFromLocationName`. Si queda a más de 1 km de la posición tomada, se avisa: «Tu ubicación queda lejos de la dirección que escribiste. Revisa que estés en tu local y vuelve a tocar el botón». No se bloquea (D-98g).
- [ ] Se guarda el punto y la tarjeta dice qué tan preciso es: «Ubicación guardada (±17 m)». Las coordenadas no se muestran (D-98c).
- [ ] Con solo la aproximada, o con precisión peor que 100 m: se guarda igual, pero la tarjeta avisa: «Ubicación aproximada: puede estar a más de 100 m de tu local. Activa la ubicación precisa para la app y vuelve a tocar el botón». Incluye «Abrir Ajustes», que lleva a los permisos de la app. «Continuar» no se bloquea (D-98d).
- [ ] Sin posición en 20 s: el aviso de hoy, más «Revisa que estés al aire libre o cerca de una ventana». Nada se guarda.
- [ ] Autollenado: el municipio sale solo de `subAdminArea`; si no viene, «Municipio» queda vacío para que el dueño lo escriba. Si `subLocality` viene vacía y `locality` es distinta del municipio, «Colonia» toma `locality` (D-98e).
- [ ] Cada toque de «Estoy en mi negocio» reemplaza la dirección con la del punto nuevo, aunque el dueño la haya editado. Un campo para el que el `Geocoder` no trae dato conserva lo que tenía. Sin resultado del `Geocoder`, no cambia nada (D-98f).

### Decisiones

- **D-98a — precisa solo en este paso.** Amplía D-30k: la precisa se pide al iniciar una ruta (nv-30, nv-94) **y** en 44_NegUbic. El punto del negocio es público en su ficha y debe ser exacto. Se pide en contexto, al tocar el botón, nunca al abrir el paso. Sin la precisa todo sigue funcionando (AGENTS §6).
- **D-98b — posición nueva de GPS para el negocio.** `LocationProvider.preciseFix(timeout, maxAge)`, nuevo, separado de `current()`, que sigue igual para Inicio y el check-in. Usa `LocationManager.getCurrentLocation` en Android 11+ y `requestSingleUpdate` en 8 a 10, con `GPS_PROVIDER`. Devuelve el origen (`GPS` o `RED`). Una posición de red nunca cuenta como precisa, aunque diga ±17 m: en la prueba era de red, decía ±17 m y estaba a más de 10 km. Sin Play Services (constitución §3).
- **D-98g — contraste con la dirección escrita.** Si ya hay calle y municipio escritos, se geocodifica la dirección hacia adelante y se compara la distancia. Con más de 1 km se avisa. Sin `Geocoder` o sin resultado, no se avisa. Es una revisión: no corrige el punto ni bloquea.
- **D-98c — precisión visible, coordenadas no.** `GeoPoint.accuracyM` ya existe. La tarjeta deja de mostrar latitud y longitud: no le sirven al dueño y así no aparecen en capturas.
- **D-98d — umbral de 100 m, sin bloquear.** Con 100 m o menos, la ruta llega a la entrada de la cuadra. No se bloquea con la aproximada porque la app debe funcionar sin permisos. Si el revisor prefiere bloquear «Continuar», basta con cambiar `Address.complete`.
- **D-98e — municipio solo de `subAdminArea` (decidido por Borre, 2026-12-03).** Municipio = `subAdminArea`; si no viene, queda vacío y «Continuar» pide escribirlo. Colonia = `subLocality` o, si falta, `locality` cuando es distinta del municipio. En la prueba con GPS (±2 m), Google solo devolvió la localidad «San Marcos», C.P. y estado, sin calle ni municipio; Google Maps muestra lo mismo, así que el dato es de Google y no de la app. Se descartó usar `locality` como municipio: un campo lleno con una localidad pasa desapercibido; uno vacío obliga a revisarlo.
- **D-98f — reemplazar todo (decidido por Borre, 2026-12-03).** El botón significa «esta es mi dirección»: cada toque sobrescribe los campos con lo que trae el `Geocoder`. Si un campo viene vacío del `Geocoder`, se conserva lo escrito para no borrar datos útiles, como el número. Lo que llenó la app sigue siendo editable después. El contraste de D-98g se hace antes de reemplazar. Reemplaza lo de «solo campos vacíos» de D-96c. Se descartó «solo lo autollenado» porque es más complejo y porque dejaba campos de una ubicación vieja junto a otros nuevos.

### No-alcance

- Mapa para mover el punto (D-34a): sigue fuera.
- Pedir la precisa en otras pantallas (Inicio, check-in).
- Guardar la precisión en la API: `ubicacion` es un `Point` y no trae precisión.
- Bloquear «Continuar» con la aproximada (ver D-98d).

### Estados

Buscando señal, guardada precisa (±m), guardada aproximada (aviso y Ajustes), sin señal (aviso), permiso negado (como hoy).

### Depende de

nv-96 (en `main`).

## 3. Contratos (API y navegación)

- Sin rutas nuevas. `PATCH /negocios/{id}/alta/2` sin cambios.
- Ajustes del sistema: `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` con el paquete de la app.

## 4. Modelo de datos

Sin Room. `LocationProvider.preciseFix()` (con su fake de pruebas), `GeoPoint.isPrecise` (≤100 m), `AddressParts` con `subAdminArea` y `locality` por separado. `Address.replaceWith(found)` sustituye a `fillBlanks`.

## 5. Seguridad y privacidad

- `ACCESS_FINE_LOCATION` ya está en el manifiesto (nv-30); solo cambia **dónde** se pide. Hay que actualizar `docs/permissions-matrix.md`.
- La posición precisa se usa solo para el punto del negocio y el `Geocoder` (D-96c). No se registra, no va a logs y no se guarda aparte.
- La tarjeta deja de mostrar coordenadas (D-98c).

## 6. Tests / Gates

- Unit: `GeoPoint.isPrecise`; `addressFromParts` con municipio y localidad (el caso real); ViewModel: precisa, aproximada con aviso, sin señal, reemplazo de todos los campos (también los editados) y conservación de los que el `Geocoder` no trae.
- Data: `AndroidLocationProviderTest` (Robolectric): descarta posición vieja, toma GPS con precisa, red sin ella, `null` al vencer el tiempo.
- UI: `OnboardingContentTest` y capturas `44_neg_ubic_*` (precisa, aproximada).
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes; sin coordenadas en logs.
- Unit: distancia entre puntos y aviso de D-98g; la red cuenta como aproximada.
- Teléfono: ubicación precisa con ±m menor a 100 y punto a menos de 100 m del local; con la red mal ubicada (como en esta prueba), aparecen el aviso de aproximada y el de distancia; con «Aproximada» aparece el aviso y «Abrir Ajustes» funciona; el municipio queda bien.

## 7. Plan de entrega

Un PR: "fix(nv-98): alta del negocio: ubicación precisa y municipio correcto". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-03): compuertas locales (1081 pruebas JVM, 0 fallos) y prueba en el Samsung (`docs/pruebas-telefono.md` #58). Falta la firma de Osmar, en especial D-98a (amplía D-30k) y D-98d (no bloquear). Deuda: `AndroidLocationProviderTest` con Robolectric.
