# Pendientes — Wherever Móvil

> Actualizado: 2026-12-02. Una rama y un PR por spec. Pruebas que esperan el teléfono: `docs/pruebas-telefono.md`.
> Métrica: pantallas que funcionan de verdad / 162 frames de la maqueta (detalle y registro de cortes en `docs/avance.md`).
> Una pantalla cuenta si tiene código, llama a la API real, maneja carga, error y vacío, tiene pruebas y se probó en el teléfono.

## % real

**162 de 162 = 100 %** con la API real (2026-12-02, 15_Llegar y 18_Navegando con #119, tras el pago de Stripe probado en #123). Tabla por área en `docs/avance.md`.

## Specs de lo que la API tiene y la app no usa (2026-12-02, sin ejecutar)

Salen de comparar las 287 rutas del backend con las que llama la app: 71 le tocan a la app. Todas en borrador, revisor Osmar.

- **Figma:** la pantalla está en la maqueta y cuenta para las 162.
- **Diseño validado:** sin frame en Figma; Osmar validó su diseño en el canvas [«Wherever — Maqueta móvil»](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA), pantallas 112 a 122. No suben el avance de 162. Decisión de Osmar (2026-12-02): lo que el diseño muestra y la API no tiene **queda fuera**; cada spec lo lista en «Diferencias con el diseño», junto con lo que se adapta a la API.
- **Nuevo:** sin diseño. nv-91 (administración) espera la decisión D-91a: en la app o en un panel web.

Orden sugerido: nv-68 (pago) → nv-70 y nv-71 → nv-69 → el resto de Figma → diseño validado.

| Spec | Qué | Origen |
|---|---|---|
| [nv-68](../specs/nv-68/spec.md) | Pagar el anticipo de una reserva | Figma |
| [nv-69](../specs/nv-69/spec.md) | Reservar todo un plan (implementada en `feat/nv-69-reservar-plan`; falta el teléfono, `docs/pruebas-telefono.md` #49) | Figma |
| [nv-70](../specs/nv-70/spec.md) | Entrar con Google | Figma |
| [nv-71](../specs/nv-71/spec.md) | Correcciones: rutas de comerciante y check-in desde la reserva | Figma |
| [nv-72](../specs/nv-72/spec.md) | Negocio: canjear cupones en el mostrador, estadísticas y borrar | Figma |
| [nv-73](../specs/nv-73/spec.md) | Negocio: cupo por hora, cobros, documentos e insignia del Sello | Figma |
| [nv-74](../specs/nv-74/spec.md) | Planes de amigos: lista, me gusta, comentarios y salir de «me apunto» (implementada; probada en el teléfono el 2026-12-05, `docs/pruebas-telefono.md` #70) | Figma |
| [nv-75](../specs/nv-75/spec.md) | Invitar a un plan, abrir un plan compartido y unirse por enlace (implementada; probada en el teléfono el 2026-12-05 salvo InvitarPlan desde ChatAmigo, `docs/pruebas-telefono.md` #72) | Figma |
| [nv-76](../specs/nv-76/spec.md) | Votaciones: crear y «Falta tu voto» (implementada; probada en el teléfono el 2026-12-05, `docs/pruebas-telefono.md` #73) | Figma |
| [nv-77](../specs/nv-77/spec.md) | Perfil de otra persona: momentos, planes, reseñas e insignias (implementada; probada en el teléfono el 2026-12-05, `docs/pruebas-telefono.md` #74) | Figma |
| [nv-78](../specs/nv-78/spec.md) | Lugar: amigos que fueron y galería de postales (implementada en `feat/nv-78-lugar-amigos-postales`; probada en el teléfono el 2026-12-06 salvo la galería con postales, `docs/pruebas-telefono.md` #77) | Figma |
| [nv-79](../specs/nv-79/spec.md) | Cupones del cliente: guardar, quitar y cupones cerca | Figma |
| [nv-80](../specs/nv-80/spec.md) | Datos personales: cambiar el teléfono (implementada en `feat/nv-80-telefono`; probada en el teléfono el 2026-12-06, `docs/pruebas-telefono.md` #75) | Figma |
| [nv-81](../specs/nv-81/spec.md) | Sin conexión: paquete del plan y sincronización (implementada en `feat/nv-81-sin-conexion`; probada en el teléfono el 2026-12-06 salvo 26_DetReserva sin red, `docs/pruebas-telefono.md` #76) | Figma |
| [nv-82](../specs/nv-82/spec.md) | Vaca: mis deudas y editar o borrar gastos | Figma |
| [nv-83](../specs/nv-83/spec.md) | Recuerdo del plan y editar o borrar momentos y postales | Figma |
| [nv-84](../specs/nv-84/spec.md) | Búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos | Figma |
| [nv-85](../specs/nv-85/spec.md) | Menú del negocio (implementada en parte en `integracion/nv85-nv90`; falta el teléfono, `docs/pruebas-telefono.md` #62) | Diseño validado |
| [nv-86](../specs/nv-86/spec.md) | Eventos del negocio: lista, crear y detalle (implementada en parte en `integracion/nv85-nv90`; falta el teléfono, `docs/pruebas-telefono.md` #63) | Diseño validado |
| [nv-87](../specs/nv-87/spec.md) | Mensajes: opciones de un mensaje (la lista pasó a nv-93) (implementada en `integracion/nv85-nv90`; falta el teléfono, `docs/pruebas-telefono.md` #61) | Diseño validado |
| [nv-88](../specs/nv-88/spec.md) | Administrar grupo (implementada en `integracion/nv85-nv90`; falta el teléfono, `docs/pruebas-telefono.md` #59) | Diseño validado |
| [nv-89](../specs/nv-89/spec.md) | Buscar por significado (implementada en `integracion/nv85-nv90`; falta el teléfono, `docs/pruebas-telefono.md` #58) | Diseño validado |
| [nv-90](../specs/nv-90/spec.md) | Avisos por canal y teléfono (implementada en `integracion/nv85-nv90`; falta el teléfono, `docs/pruebas-telefono.md` #60) | Diseño validado |
| [nv-91](../specs/nv-91/spec.md) | Administración de la plataforma (decidir dónde vive) | Nuevo |
| [nv-92](../specs/nv-92/spec.md) | Cuenta borrada al momento y autores anónimos (backend nv-104; implementada en `feat/nv-92-cuenta-borrada`, falta el teléfono, `docs/pruebas-telefono.md` #52) | Cambio de contrato |
| [nv-93](../specs/nv-93/spec.md) | Mensajes con amigos a un toque: botón en Inicio con no leídos, lista de conversaciones y burbuja en Amigos (implementada en `feat/nv-93-mensajes-acceso`) | Pedido de Osmar |

## Lo que falta, por área (2026-11-25, para repartir)

Tabla por área en `docs/avance.md`. Prioridad: primero lo que ya tiene código en `main` y solo falta probar contra staging (suma rápido al %), luego lo que falta construir. Una línea = una tarea = una rama y un PR.

### 1. Negocios/Sello (27/27 al fusionar #110 y nv-67; probadas todas en el teléfono)
- ✅ Resuelto (backend `0481d82`, 2026-11-25: el expediente usa el bucket privado; «Cafe Prueba QA» llegó a revisión el 2026-11-26). Antes: P1 · Backend (Osmar): arreglar el 503 «expediente no disponible» de `POST /negocios/{id}/documentos` en staging; bloquea enviar el alta a revisión y todo el Modo negocio. Según el contrato, ese 503 sale «sin `DATA_KEYS` o sin bucket»: es configuración de staging, no código.
- Cómo probar el alta en staging (Osmar, 2026-11-25):
  - **409 `alta_cerrada`:** solo se suben documentos a un negocio en `borrador` o `rechazado`. Con uno ya aprobado (p. ej. «Restaurante Cafe Madero» de la cuenta QA) siempre da 409: hay que crear un alta nueva.
  - **422 `consentimiento_requerido`:** la cuenta debe haber aceptado el consentimiento `datos_negocio`.
  - **401 o 403 después de crear el negocio:** la app debe refrescar el token (`requiere_refresh: true`), porque ahí se agrega el rol `comerciante`. **Bug (2026-11-25):** nv-34 lee `requiere_refresh` (`BusinessOnboardingDraft.requiresRefresh`) pero nada lo usa, y `TokenRefreshAuthenticator` solo renueva ante 401: con el 403 del rol faltante el alta se atora. Arreglo: forzar el refresh tras crear el negocio; toca `core/network` (Issue a Jorge). **Arreglado en nv-100** (falta la prueba en teléfono).
- ✅ nv-34: alta 42 a 47 con «Cafe Prueba QA», que llegó a revisión y quedó aprobado (`docs/pruebas-telefono.md` #38).
- ✅ nv-35: 48, 49, 50 y 56 probadas el 2026-11-30 con reservas reales de Borre (#39). `NegCheckin · Familia Ortega` (pago pendiente) probada el 2026-12-01 con el anticipo de nv-66 (#47). Luis Hernández, Ana y amigos y Jorge M. («Pagado · Anticipo cobrado») probadas el 2026-12-02 con una reserva pagada con Stripe (nv-68) y nv-67 (#48). Arreglos de la prueba en nv-67: check-in con pago pendiente da 409 «Este código ya se usó» y 55 muestra las horas en UTC.
- P2 · Backend (Osmar): `POST /negocios/{id}/reservas/escanear` responde 409 `codigo_ya_usado` a cualquier reserva que no esté `confirmada` (también `bloqueada` por anticipo sin pagar). Un código propio (p. ej. `anticipo_pendiente`) evitaría confundirlo con un código usado. La app ya lo evita (nv-67, D-67a): solo confirma reservas `confirmada` y explica el resto.
- ✅ nv-36: 51, 52 (con IA) y NegMomentos probadas el 2026-11-30 (#40), con el QR del mostrador de nv-64.
- ✅ nv-37: 53, 54 y 55 probadas el 2026-11-30 (#41).
- ✅ nv-38: 57, 58, 87, 88, 89 y 90 probadas el 2026-11-30 (#42). Los datos fiscales no se vuelven a mostrar: la API los cifra y no tiene `GET` (por diseño).
- P0 · Fusionar en orden #88 (nv-59) → #101 (nv-61) → #102 (nv-62), y #99 (nv-60), #103 (nv-63), #104 (nv-64) y #84 (nv-58) cuando haya revisión: sin #88, la app de `main` no abre el Panel de un negocio aprobado.
- ✅ Resuelto en staging (backend nv-96, 2026-12-01; visto en el teléfono el 2026-12-02: 55 abre con el anticipo guardado). El issue wherever-backend#164 sigue abierto: se puede cerrar. Antes: `GET /negocios/mios` no devolvía `reservas_config`. Mientras tanto «Recibir reservaciones» sigue en «Configurar» y guardar el cupo vuelve a mandar los valores de nv-61 (D-61b), pisando lo que hubiera.
- P2 · Jorge (diseño): «Ya llegué» solo existe en las paradas de un plan (nv-30, D-30b). Quien reserva sin plan no puede hacer check-in, ni reseñar o dejar un momento de esa visita. Propuesta: «Ya llegué» en la reserva del día y en 33_Detalle, que abra la misma pantalla de llegada sin plan (`POST /checkins` no exige `plan_id`). Anotado en `docs/revision-jorge.md`.
- P3 · Confirmación manual de reservas: la API la soporta (`confirmacion: manual`), pero ninguna pantalla deja elegirla; nv-61 guarda `automatica` (D-61b).
- P3 · `groups/ui/MeetingPointViewModel.kt` manda la hora con `OffsetDateTime.toString()`, que omite los segundos en cero (el mismo 422 de nv-60). Área de Diego.
- P1 · Backend/Jorge: tras crear el negocio la API manda `requiere_refresh: true` (agrega el rol `comerciante`), pero la app no renueva el token y `TokenRefreshAuthenticator` solo actúa ante 401; las rutas del dueño dan 403. Arreglo en `core/network`: Issue #78 (asignado a Jorge; ver `specs/nv-57` No-alcance). **Visto el 2026-12-02 en el Samsung con Borre: al volver a abrir el alta, la app no ve el borrador y crea otro** (`POST /negocios` 201 a las 18:29 y a las 18:31; quedan 2 borradores de Borre en staging). Mientras no se arregle, probar el alta de corrido o cerrar sesión y volver a entrar tras crear el negocio. **Arreglado en nv-100** (`SessionRefresher` compartido; renueva tras `requiere_refresh`); cierra #78 al fusionarse.
- ✅ 34_Sello probado el 2026-11-30 desde la ficha de Restaurante Cafe Madero (#43).
- P3 · Marcar en las specs nv-34, nv-35 y nv-37 los frames ya construidos (las casillas siguen sin marcar).

### 2. Social (40/40)
- P1 · Probar 47_PuntoMedio en el teléfono con dos cuentas QA en el mismo grupo.
- P2 · 42_Compartir: hoja para compartir plan o lugar.
- ✅ 07_EncuentraAmigos y su variante «solicitud enviada» probadas en el emulador con una agenda de prueba (2026-12-01, `docs/pruebas-telefono.md` #17).
- P3 · Variantes `ChatAmigo · *`, `GrupoChat · *` y `PerfilAmigo · *`: revisar contra Figma y probar.

### 3. Planes/IA (22/22)
- ✅ nv-30: 15_Llegar y 18_Navegando con `GET /geo/ruta` (`feat/nv-30-rutas`, 2026-12-02, D-30k), probadas en el emulador y en el Xiaomi contra staging (`docs/pruebas-telefono.md` #51).
- P2 · Pasos calle por calle: staging responde `fuente: estimada` porque falta la llave de ORS en el servidor (backend). Cuando la carguen, repetir #51 y revisar los íconos de maniobra.
- P3 · Constitución E-04 dice «rutas paso a paso en la app de mapas del teléfono»: cambiarlo a `GET /geo/ruta` (propuesta en `docs/revision-jorge.md`).
- ✅ 26_CheckinOk con el código del mostrador (2026-12-01, `docs/pruebas-telefono.md` #40).
- P3 · 39_Plan: tras un check-in válido la parada sigue mostrando «Ya llegué»; marcarla como visitada si la API lo da.
- P2 · Check-in por ubicación desde «Ya llegué» de 39_Plan: con solo la aproximada no pasa (~2 km contra ≤ 100 m, D-30g). Desde 18_Navegando con la precisa sí pasa (probado el 2026-12-02, #51).
- P3 · Generando: el resultado muestra el chip «Sin_dato» (valor crudo de `compania`); falta traducirlo u ocultarlo.
- ✅ nv-26: `Vaca · todos pagaron` probada contra staging (2026-11-29, `docs/pruebas-telefono.md` #32). 13_Mapa, 14_MapaFull y `Plan · *` también.
- ✅ nv-23: `Generando` 4/4 probado en el emulador con el GPS en Tula (2026-12-01, `docs/pruebas-telefono.md` #40).
- P3 · nv-28 sin red: etiqueta de estado y planes en Room (`nv-56`).

### 4. Detalle de lugar (22/22)
- ✅ nv-68 pago (PR #114): 35_Pasarela, 36_PagoError y `DetReserva · *` probados en el teléfono el 2026-12-02 con Stripe en modo de prueba (`docs/pruebas-telefono.md` #46).
- P3 · nv-68: entre la hora límite del apartado y el barrido del backend (cada 5 min) la reserva sigue «Apartada» con «Pagar anticipo»; al tocarlo sale bien «Tu lugar ya no está apartado» (410). Se podría ocultar el botón con `bloqueo_expira_en`.
- P3 · nv-68: una tarjeta rechazada se avisa dentro de la PaymentSheet (que sigue abierta); 36_PagoError solo sale al cerrar la hoja, con el texto de «Cerraste el pago». Es como funciona Stripe; revisar con Jorge si el frame pide otra cosa.
- ✅ nv-27: 27_Cancelar probada contra staging (2026-11-29, `docs/pruebas-telefono.md` #33).
- ✅ nv-27: 38_CambiarHora como hoja del frame (día, hora disponible, política, «Confirmar cambio»), probada en el Xiaomi (#45).
- ✅ nv-27: variantes `DetReserva · *` («Apartada» y «Anticipo pagado») probadas con el pago (#46).
- ✅ nv-21: `Detalle · *` con reserva probada contra staging (#33).
- ✅ nv-21 D-21a (`feat/portada-mapa`, 2026-11-26): sin foto, la tarjeta y la ficha muestran el mapa de OSM de la ubicación real. Staging no tiene fotos de negocios (`foto_portada` vacía, `fotos: []`); las sube el dueño desde 87_NegGaleria (cuenta Prueba QA para Cafe Madero).

### 5. Inicio/Feed (15/15)
- ✅ Rama `feat/nv-17-inicio-completo` (2026-12-01): planes de amigos con `GET /planes/amigos` en Inicio y Amigos, 29_PlanAmigo, `PlanAmigo · *`, 14_MeApunto, `Historia · *` (título, corazón, responder con el momento adjunto, Hacer mi versión) y 15_Crear con sus cinco opciones; probado en el Xiaomi (`docs/pruebas-telefono.md` #44). PR #115.
- ✅ Backend: `plan_id` ya llega a los amigos en `GET /momentos/{id}` (bloqueo de #34 resuelto).
- ✅ 13_Reacciones: «Agregar» y «Pendiente» según `relacion` (#98); `Reacciones · solicitud enviada` probada contra staging (2026-11-30).
- P3 · 14_MeApunto: casillas «¿A qué paradas vas?» del frame (la API apunta al plan completo).
- P3 · 10_Inicio: corazón de favoritos en las tarjetas de «Cerca de ti».

### 6. Otros (6/6)
- ✅ nv-29 Cupones: 29_Cupones, 47_DetCupon y `DetCupon · *` probados en teléfono contra staging con la cuenta QA B (2026-11-26, `docs/pruebas-telefono.md` #26). PR #75. Las variantes de monto y regalo, con cupones creados en Cafe Madero, también (2026-11-30, #35).

### 6b. Cuenta y acceso: códigos de 6 dígitos (nv-58)
- ✅ Código integrado (PR #84, 2026-11-30): Verificar correo y Nueva contraseña mandan el código de 6 dígitos que piden nv-91 y nv-94 del backend.
- ✅ Probados en el teléfono contra staging: #36 (restablecer, 2026-12-02, Borre) y #37 (verificar, 2026-11-30).

### 7. Técnico (no suma frames)
- P2 · Actualizar `docs/evaluacion-profesor.md`: su tabla «Respuestas» es la línea base del 2026-11-20 (66 %, 91 endpoints, sin MCP). Cifras medidas el 2026-12-02 sobre `main` `0eed495` (CI `46919765712`): seguridad 22,5/25 = 90 % (`main` sin protección de rama, control 8 en 0); Mobile Top 10 9 cumplen y M7 parcial; 191 endpoints en 27 interfaces + S3; 955 pruebas JVM (~604 unitarias, 54 de seguridad en 16 clases, 278 de integración con MockWebServer, 15 de arquitectura, 4 de capturas con 394 PNG) y 80 instrumentadas en 33 clases; cobertura 82,5 %; 5 subagentes y 27 skills; MCP Figma (`.mcp.json`); 6 funciones de IA generativa (plan, otra idea, título de cupón, descripción del negocio, respuesta a reseña, consejo del día); push en 5 flujos; métodos de repositorio sin prueba de integración según Kover (alta del negocio, consejo, cobro, contactar, desbloquear, eventos, planes de amigos, contactos, categorías, recientes, menú, favoritos, editar perfil, agregar/cambiar parada, clonar y borrar plan, entre otros).
- Subir a SDK 37 + AGP 9.1 para poder integrar AGP 9.5.2 (#65), coil 3.6.3 (#63) y los PR #8–#12.
- Arreglar las 16 pruebas JVM que fallan por MockK (ByteBuddy no se adjunta a la JVM local).

## Pruebas con staging en el Xiaomi (2026-11-22, domingo con staging encendido)

- **Cuentas QA A y B** (datos de prueba creados por la API: check-in en Deportivo Hidalgo, reseña de B, dos planes de B con grupo e invitación a A).
- **nv-33 Ayuda (1/1):** buscar sin acentos («cupon» → cupón), acordeón, reporte. Se llega también desde los enlaces de términos de 05_Registro.
- **nv-32 Reseñas (8/8):** 77 con la visita real → 68 → 78 (cinco aspectos) → 69 publicada; 79 editar (`If-Match`) y eliminar con confirmación y «Reseña eliminada»; 80 con la reseña de B, Útil, filtro y Reportar.
- **nv-31 Recuerdos (13/13):** 76 vacío, 71 con permiso de cámara en contexto, 72 postal (Clásica y Polaroid), 73 álbum, 74 por plan (vacío), 75 compartir, descargar (MediaStore) y eliminar, «ya no está disponible», 70 publicar un momento (B lo ve en su feed). Las variantes `PostalVer · *` son el mismo componente con otros datos.
- **nv-25 (pruebas #9 y #10):** Mis grupos con dos invitaciones reales: «No voy» → `declinado`, «Unirme» → `confirmado`; chat en los dos sentidos (sondeo de 5 s); sin red el texto se conserva y se manda al volver.
- **Bugs encontrados y arreglados** (rama `feat/boceto2-iconos-fotos`): Ayuda sin sesión mostraba «Autenticación requerida» al reportar; Mis reseñas con doble margen arriba; «1 reseñas» y «1 postales» sin plural; el álbum no se recargaba al volver de guardar o eliminar; «Por plan» vacío quedaba en blanco; el sello cortaba «Whereve / r»; el texto rechazado por la moderación solo decía «Datos inválidos» escondido bajo los botones.
- **No se pudo en el teléfono:** Deshacer de «Reseña eliminada» (cada lectura de pantalla tarda más que los 5 s del aviso; lo cubre `MyReviewsViewModelTest`) y 74 con un recuerdo de plan (hace falta check-in dentro de un plan).

## Rediseño Boceto 2 (2026-11-22)

- Rama `feat/boceto2-rediseno`, guía `docs/diseno_boceto2.md`. Hecho: tokens exactos de Figma, logo nuevo, barra de 5 con "+" y hoja 15_Crear, "Continuar con Google" (avisa "llega pronto": la API no lo tiene) y campos de 52 dp.
- **No cambia el %:** 15_Crear funciona a medias (navegan "Armar un plan con IA" y "Planear con amigos"; las otras 3 dicen "Próximamente" hasta que existan sus pantallas).
- **Probado en el Xiaomi (sin servidor, de noche):** barra, hoja con scroll en horizontal, IA → Armar un plan, amigos → Mis grupos. Suite de UI en el teléfono: 38/43 en horizontal; en vertical solo falla `GroupsContentTest.chatEnviaReintentaYAvisaSinRed` (ver Bugs).
- **10_Inicio de Figma (rama `feat/boceto2-inicio`):** portada con la foto del primer lugar recomendado (sin foto, degradado azul) y degradado de Figma; chip de ciudad y campana en círculo translúcido; "¿Qué hacemos hoy, Osmar?"; buscador "Tacos, relax, aventura…" con chispa naranja → Armar un plan con IA; "Cerca de ti" en carrusel de tarjetas-foto de 160 × 184 ("Para ti"/"Cerca", nombre, "8 min a pie · 4.8") con "Ver todo" → Explorar; "Planes de tus amigos" (momentos con plan, "Ver más" → pestaña Amigos). Mantener presionada una tarjeta = "No me interesa" (con Deshacer). Compañía y "Para este momento" bajan al final; el chip de clima sale de la portada (`docs/revision-jorge.md`).
- **Falta del Boceto 2:** corazón de favoritos y paradas en las tarjetas de Inicio (la API del feed no trae esos datos), íconos SVG de Figma en el resto de la app, fotos en el resto de las tarjetas.

## nv-17 feed de amigos (2026-11-20, noche)

- Rama `feat/nv-17-feed` (sale de `wip/pausa`), PR a `main`. Compuertas locales en verde: ktlint, detekt, lint, unitarias + capturas, kover, debug y release, critic, sdd, specs, routes, strings, coverage 79,7 %, semgrep 0. Delta 27,5 % (advisory).
- **Probado en el teléfono (Xiaomi, staging):** cuenta A ve el momento de B en Amigos con foto real; abre 17_PostDetalle. `FriendsFeedTest` (vacío; Agregar → Solicitud enviada) verde en el teléfono.
- **Arreglos de esta vuelta:** botones de 29_PlanAmigo apilados ("Hacer mi versión" se cortaba); tinte de fondo mientras carga la foto del momento (se veía un hueco gris/blanco); plurales `many`; rutas `MomentRoute` y `FriendPlanRoute` en `docs/routes.md`.
- **Falta:** 29_PlanAmigo y 14_MeApunto en el teléfono: hace falta un momento de staging con `plan_id` (B publica un momento desde un plan público). Historias, reacciones y comentarios ya con la API real y probados (2026-11-24, #68).
- **Siguiente:** nv-25 Grupos y chats (27_AmigoOpc y 25_MiCodigo ya en `main`).
- **Protección de `main`:** regla en `.github/rulesets/main.json`; solo Osmar aprueba (ver `CONTRIBUTING.md`, "Aprobación").

## Reparto del equipo (desde 2026-11-22)

Reglas: `CONTRIBUTING.md`. Cada spec es una rama y un PR a `main`, aprobado por Osmar. Frames que faltan por construir al 2026-11-22, sin contar los PR abiertos.

| Responsable | Área | Specs | Faltan | Lista de trabajo |
|---|---|---|---|---|
| Jorge | Social y Explorar; compartido (theme y `core/designsystem`, navegación, cliente de API, CI) | nv-20, nv-21, nv-25 | 14 (+4 por probar) | `docs/equipo/jorge.md` |
| Diego | Cupones del negocio; cerrar #42, #45 y #48 | nv-37 | 3 | `docs/equipo/diego.md` |
| Borre | Planes (desde el 2026-11-22) y Modo negocio | nv-23, nv-24, nv-26, nv-30, nv-56; nv-35, nv-36, nv-38 | 30 | `docs/equipo/borre.md`, `docs/itinerario-planes.md` |
| Osmar | Reserva, pago y cupones; feed social; backend que bloquea; revisor único | nv-17, nv-27, nv-29 | 19 | `docs/equipo/osmar.md` |

Reparto anterior (tres personas, 2026-11-20), con lo que funciona por área:

| Responsable | Área | Specs | Frames | Funcionan | Lista de trabajo |
|---|---|---|---|---|---|
| Jorge | Cuenta y acceso | nv-06 a nv-16 | 17 | 16 (+1 local) | `docs/pendientes.md` |
| Jorge | Descubrir: Inicio, Búsqueda, Explorar, Favoritos | nv-17, nv-19, nv-21, nv-22 | 29 | 19 | `docs/pendientes.md` |
| Jorge | Social: Notificaciones, Amigos, Grupos y chats | nv-18, nv-20, nv-25 | 31 | 18 | `docs/pendientes.md` |
| Jorge | Planes: IA, detalle, Vaca, Mis planes, día del plan | nv-23, nv-24, nv-26, nv-28, nv-30 | 22 | 9 | `docs/pendientes.md` |
| Jorge | Reserva, pago y cupones | nv-27, nv-29 | 15 | 4 | `docs/pendientes.md` |
| Jorge | Compartido: theme y `core/designsystem`, navegación, cliente de API, CI | — | — | — | Issues de Osmar y Diego |
| Diego | Recuerdos, Reseñas y Ayuda | nv-31 a nv-33 | 22 | 22 | `docs/equipo/diego.md` |
| Osmar | Modo negocio | nv-34 a nv-38 | 26 | 0 | `docs/equipo/osmar.md` |

## Estado (2026-11-20)

- **Área 1 (Cuenta y acceso): 16/17.** Solo falta `83_Insignias`, bloqueada por backend (`GET /usuarios/yo/insignias` no existe). Todo lo demás tiene captura y se probó en el teléfono (Xiaomi 2207117BPG, Android 12) contra staging.
- **Área 2 (Descubrir): 14/29.** nv-19 Búsqueda y nv-22 Favoritos completas. Lo que falta está bloqueado:
  - nv-17 Inicio (12 frames: feed de amigos, historias, publicaciones, reacciones, Me apunto, hoja Crear, plan de amigo): `/feed`, `/publicaciones` e `/historias` dan 404 en staging (2026-11-20).
  - nv-21 `32_ExpMapa`: hecho con osmdroid (D25) y probado con staging el 2026-11-23. `34_Sello`: `GET /lugares` no filtra por Sello y la tarjeta no trae `sello_excelencia`. Staging ya tiene lugares reales (fichas probadas el 2026-11-23).
- **Pruebas en teléfono que quedan** (juntas, para cuando haya con qué):
  1. Diálogo de avisos de `08_Permisos` en Android 13+ (este teléfono es Android 12).
  2. `NuevaContrasena` con un enlace real (staging no manda correos).
  3. Foto en Editar perfil (cámara y galería) tras los últimos cambios.
  4. Ficha de lugar, reservas y Explorar con negocios reales (cuando se importe la semilla).
  5. APK de release en el teléfono (aviso de R8, nv-41).
- **Cuentas QA en staging:** A (teléfono), B (`qa_b92693`, amiga de A), C (`qa_c91961`, solicitud pendiente de A). Credenciales solo en el scratchpad local, nunca en el repo.

## Área 1 — Cuenta y acceso: inventario (2026-11-20, revisado en el código y en el teléfono)

| # | Frame | Pantalla / archivo | Estado | Falta para "terminada" |
|---|---|---|---|---|
| 1 | `01_Bienvenida` | `WelcomeScreen.kt` | funciona | — (versión mínima y mantenimiento por nv-16, `GET /configuracion`) |
| 2 | `03_Login` | `LoginScreen.kt` | funciona | prueba en teléfono (doble toque, giro, sin red) |
| 3 | `03_Recuperar` | `RecoverScreen.kt` | funciona | prueba en teléfono |
| 4 | `04_RevisaCorreo` | `CheckEmailScreen.kt` | funciona | prueba en teléfono |
| 5 | `NuevaContrasena` | `NewPasswordScreen.kt` | funciona | captura lista (normal y enlace vencido); prueba en teléfono con enlace real cuando staging mande correos |
| 6 | `05_Registro` | `RegisterScreen.kt` | funciona | — (prueba en teléfono 2026-11-20: fecha, correo disponible, términos) |
| 7 | `06_Gustos` | `TastesScreen.kt` | funciona | — (prueba en teléfono 2026-11-20) |
| 8 | `08_Permisos` | `PermissionsScreen.kt` | funciona | — (probada en teléfono Android 12, 2026-11-20; falta ver el diálogo de avisos en Android 13+) |
| 9 | `06_PermisoSys` | diálogo del sistema | hecha | se dispara desde `08_Permisos` y desde Inicio |
| 10 | `85_Ajustes` | `SettingsScreen.kt` | funciona | — (captura y prueba en teléfono 2026-11-20: el cambio persiste al reabrir) |
| 11 | `81_Perfil` | `ProfileScreen.kt` | funciona | — (arreglado el corte sobre la barra, nv-55) |
| 12 | `82_EditarPerfil` | `EditProfileScreen.kt` | funciona | prueba en teléfono de la foto |
| 13 | `83_Insignias` | `BadgesScreen.kt` | **bloqueo backend** | `GET /usuarios/yo/insignias` no existe (404 en staging, no está en el backend); vista previa y captura |
| 14 | `84_DatosPers` | unido a `EditProfileScreen.kt` (D09) | funciona | — |
| 15 | `28_PrivSocial` | `PrivacyScreen.kt` | funciona | — (captura y prueba en teléfono 2026-11-20) |
| 16 | `EliminarCuenta` | `DeleteAccountScreen.kt` | funciona | — (captura y prueba en teléfono 2026-11-20: ELIMINAR → Login). nv-92: borrado al momento (204 → Bienvenida) y 409 `reservas_futuras`; sin «Eliminación pendiente» |
| 17 | `89_SinConexion` | `feature/status/` (capa en `MainActivity`) | hecha (2026-11-20) | — (probada en teléfono; "Disponible sin internet" espera Room de planes/reservas) |

Bugs conocidos del área: Bienvenida en horizontal (✅ nv-55); enlaces corridos (✅ nv-55); tema oscuro sin selección visible (✅ nv-55); Perfil cortado (✅ nv-55).

## Lo que faltaba al 2026-11-20 (histórico)

### 1. Subir todo a GitHub
- [x] Búsqueda (nv-19) de `wip/pausa` a `main`, con las 7 compuertas en verde.
- [x] Pestaña Personas de Buscar en el teléfono (2026-11-20): Amigos, Agregar y Solicitud enviada; la búsqueda no trae la relación y se cruza con amigos y enviadas.
- [x] PR de Dependabot #5, #6 y #7 (GitHub Actions): integrados juntos en `a333916`, CI de `main` en verde.
- [x] PR #23 (`actions/setup-java` 6.2.0): CI en verde, se integra.

### 2. Diseño normativo (todas las pantallas)
- [x] Tokens en `core/designsystem/Dimens.kt` (espaciado 4/8, radios, formas, trazos, elevaciones, tamaños) y norma en `docs/diseno.md` (nv-55). `analisis/` no existe: se usó la maqueta y `docs/figma-inventory.md`.
- [x] Regla de detekt `HardcodedDesignValue` (módulo `detekt-rules/`): 207 `dp` sueltos en 34 archivos pasados a tokens.
- [x] Componentes únicos (diálogo, botones de texto e ícono, snackbar, progreso, skeleton) y regla de Konsist que prohíbe los de Material en pantallas.
- [ ] Revisión pantalla por pantalla contra la maqueta: comparación maqueta | render en `docs/pruebas/comparacion/` para las 8 principales; capturas del teléfono de Inicio, Perfil y Mis planes en `docs/pruebas/nv55/` (2026-11-19). Falta el resto de pantallas.
- [x] Transiciones iguales en todo el grafo (`NavMotion`) y `ListSkeleton` en las 7 listas.
- [ ] Accesibilidad: 48 dp en botones de texto e ícono y filas de diálogo, descripción en la carga ✅; falta revisar contraste y letra grande en el teléfono.
- [x] Pruebas de captura (Roborazzi): 8 pantallas × claro, oscuro y chica con letra grande.

### 3. Terminar lo que está a medias
- [x] nv-11 Permisos en contexto (2/2), probado en teléfono 2026-11-20.
- [ ] nv-21 Explorar y lugares (5/8).
- [ ] nv-23 Crear plan con IA (4/6).
- [ ] nv-24 Plan: detalle y edición (3/5).
- [ ] nv-20 Amigos (12/15): 27_AmigoOpc y 25_MiCodigo (QR con ZXing) hechos. Falta 07_EncuentraAmigos (contactos: permiso `READ_CONTACTS` en la matriz) y variantes.
- [ ] nv-27 Reserva y pago (4/10): pago.
- [x] nv-17 Inicio y feed (15/15, PR #115, 2026-12-02).
- [x] nv-19 Búsqueda (4/4).
- [ ] nv-14 Insignias con API real (cuando exista el endpoint).

### 4. Lo que está en 0 %
- [x] nv-16 Sin conexión (1), probado en teléfono 2026-11-20
- [ ] nv-25 Compartir, grupos y chats (12): 44_MisGrupos y 45_GrupoChat funcionan (2 de 12)
- [ ] nv-26 Vaca virtual y gastos (4)
- [ ] nv-29 Cupones (5)
- [ ] nv-30 El día del plan (5)
- [x] nv-31 Recuerdos y postales (13)
- [x] nv-32 Reseñas (8)
- [x] nv-33 Ayuda (1)
- [ ] nv-34 a nv-38 Modo negocio (26)

## Endpoints que faltan o fallan

| Endpoint o servicio | Problema | Afecta | Mientras tanto |
|---|---|---|---|
| Negocios en staging | `/categorias` y `/lugares` vacíos; falta `POST /admin/negocios/importar` con `docs/semilla-negocios.csv` (cuenta de administrador) | Inicio, Explorar, ficha, reservas | Estado vacío |
| SMTP en staging | No salen los correos de verificación ni de recuperación | nv-08 | Pegar el enlace en "Revisa tu correo" |
| `APP_LINK_BASE` | Necesita dominio `https` con `/.well-known/assetlinks.json` | Enlaces del correo | `wherever://restablecer` |
| `GET /usuarios/yo/insignias` | No existe | Insignias (nv-14) | `LocalBadgesRepository` |
| Tipos de push | Faltan reserva, "pide tu reseña" y "Es hora de salir" | nv-18, nv-27, nv-30 | Destino genérico Avisos |
| `GET /inicio` | Exige `lat`/`lng` (422 sin ellos) aunque `docs/endpoints.md` no lo dice | Inicio sin ubicación | Zona de respaldo |
| `PATCH /usuarios/yo` | Exige `If-Match` (400 sin ella); no documentado | QA | Leer la versión antes |
| Límite de peticiones | Logins repetidos dan 429 | QA | Caché de tokens de 10 min |

## Bugs conocidos

| Bug | Estado |
|---|---|
| Bienvenida en horizontal: los íconos tapan el texto (nv-06) | ✅ arreglado: la ilustración solo se dibuja si cabe y el contenido se desplaza (captura `01_bienvenida_horizontal`) |
| Tema oscuro: pestaña activa de la barra inferior y del selector invisibles; enlaces en blanco (primario = `RouteBlueTint`) | ✅ arreglado: `RouteBlueLight`, `InkRaised`, `InkTrack` en la paleta oscura; `RouteBlue` fijo en textos → `colorScheme.primary` |
| Enlaces de texto corridos 12 dp respecto al margen de su columna (p. ej. "Buscar lugares", "Armar un plan") | ✅ arreglado: `WhereverTextLink` sin relleno lateral |
| Foto de perfil: Editar perfil mostraba iniciales aunque hubiera foto | ✅ arreglado (con prueba en `ProfileViewModelsTest`) |
| Irregularidades de diseño entre pantallas (valores sueltos, componentes duplicados) | ✅ arreglado (nv-55) |
| Línea del traslado descentrada respecto al círculo numerado (Detalle del plan) | ✅ arreglado (nv-55) |
| Barra de progreso distinta en Insignias y en la ficha | ✅ arreglado (`WhereverProgressBar`) |
| APK de release sin probar en el teléfono (aviso de R8, nv-41) | abierto |
| Búsqueda de personas daba 422 con menos de 3 caracteres | ✅ arreglado (valida en la app) |
| Gustos con alergias daba 422 | ✅ arreglado (nv-43) |
| Fila de solicitud ya respondida en Avisos sin mensaje | ✅ arreglado (nv-18) |
| Barra inferior estirada a toda la pantalla tras agregar el "+" (Boceto 2) | ✅ arreglado antes de integrar (`BottomBarCreateTest`) |
| Hoja inferior sin scroll: en horizontal las últimas opciones quedaban fuera | ✅ arreglado (`WhereverBottomSheet` con scroll) |
| Login: "¿No tienes cuenta?Crea una" sin espacio entre texto y enlace | arreglado (espacio de 4 dp) |
| Inicio en horizontal: la barra de navegación del sistema tapaba la campana y la chispa de IA (visto en el Xiaomi) | arreglado (márgenes laterales del Scaffold) |
| Inicio sin servidor: "Cerca de ti" con "Ver todo" quedaba sin nada debajo del aviso de error | arreglado (se oculta con error y sin lugares) |
| `GroupsContentTest.chatEnviaReintentaYAvisaSinRed` falla en el Xiaomi: el teclado tapa "No se envió" en la actividad de prueba | abierto (pasa en el emulador de la CI) |
| Pruebas de UI en el teléfono en horizontal: 4 fallan porque la pantalla queda baja (Fecha, Mi código, Grupos, Insignias) | correr con el teléfono en vertical |

## Ramas y PR sin integrar

| Rama / PR | Estado | Motivo |
|---|---|---|
| Todas las ramas salvo `main` (feat, fix, docs, spec, chore, integra y las de Dependabot de #11 y #12) | borradas (local y remoto) el 2026-11-19 | `git cherry main <rama>` vacío; las de Dependabot solo tenían el bump de sus PR cerrados. Solo queda `main` |
| #12 core-ktx 1.19.1 | **cerrado** el 2026-11-19 | `checkDebugAarMetadata` falla: exige `compileSdk 37` y AGP 9.1.0; el proyecto está en SDK 36 / AGP 9.0.1. Reabrir al subir a SDK 37 |
| #8 okhttp 5.5.1, #9 hilt 1.4.0, #10 navigation 2.10.2, #11 compose-bom 2026.09 | **cerrados** el 2026-11-19 | probados uno por uno en `main`: `assembleDebug` falla en `checkDebugAarMetadata`, exigen `compileSdk 37` y AGP 9.1.0 (hilt arrastra lifecycle 2.11.0; el BOM, material-ripple 1.12.1). Sin SDK 37 en el equipo (dl.google.com no responde). Retomar todos juntos al subir a SDK 37 + AGP 9.1 |
| #5 setup-gradle 6.4.1, #6 checkout 7.0.1, #7 upload-artifact 7.0.2 | integrados en `a333916` | CI de `main` en verde |

## Entorno (para retomar rápido)

- JDK 17: `…/ceb6bb66-…/scratchpad/jdk17dl/jdk-17.0.20.1+1` (temporal; ver `docs/revision-jorge.md`).
- Teléfono Xiaomi: `adb shell appops set com.wherever.mobile 10021 allow` tras cada reinstalación; no bloquear la pantalla (tiene PIN).
- Cuentas QA en staging (`@example.com`); credenciales solo en el scratchpad, nunca en el repo.
