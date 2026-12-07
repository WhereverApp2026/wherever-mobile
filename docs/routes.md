# Rutas de navegación — vivo (nv-01)

> Fuente de contratos de navegación. Las specs solo enlazan, no duplican. Constitución §4 y §6.
> Las filas de pantallas del producto se agregan con su spec (`nv-04+`).

| Ruta | Pantalla | Permisos | Visible en | Spec |
|---|---|---|---|---|
| `WelcomeRoute` | Bienvenida | ninguno | release | nv-06 |
| `LoginRoute` | Iniciar sesión | ninguno | release | nv-07 |
| `RegisterRoute` | Registro | ninguno | release | nv-09 |
| `RecoverRoute` | Recuperar contraseña | ninguno | release | nv-08 |
| `CheckEmailRoute(email, onboarding)` | Revisa tu correo: verificar con el código de 6 dígitos. Tras 05_Registro con `onboarding = true` (verificar o «Hacerlo después» → Gustos); desde Perfil, Datos personales y Reservar (403 `correo_no_verificado`, sin `email`: lo toma del perfil) | ninguno | release | nv-08, nv-58, nv-97 |
| `TastesRoute(fromSettings)` | Gustos | ninguno | release | nv-10 |
| `PermissionsRoute` | Permisos (paso 3 de 3) | ninguno | release | nv-11 |
| `HomeRoute` | Inicio con recomendaciones, clima y eventos | ubicación aproximada (opcional, en contexto) | release | nv-47 |
| `ExploreRoute(query, category, seal)` | Explorar: búsqueda, filtros (con «Con Sello») y recientes | ubicación aproximada (opcional) | release | nv-47 |
| `PlaceRoute(id, origin)` | Ficha del lugar; con una reserva hoy aquí, «Registrar llegada» → `ArrivalRoute`; amigos con un plan aquí y tira de postales → `PlacePostcardsRoute` | ninguno | release | nv-47, nv-71, nv-78 |
| `SealRoute` | 34_Sello: qué es el Sello de Excelencia, su regla y los negocios con Sello cerca | ubicación aproximada (opcional) | release | nv-21 |
| `MomentRoute(id)` | Publicación de un amigo (17_PostDetalle) | ninguno | release | nv-17 |
| `FriendPlanRoute(id, join)` | Plan de un amigo con Me apunto o «Ya no voy», Hacer mi versión, me gusta y comentarios (29_PlanAmigo); `join` abre 14_MeApunto al cargar | ninguno | release | nv-17, nv-74 |
| `SharedPlanRoute(code)` | Plan compartido por enlace: vista pública (paradas, cupo, costo por persona) y «Unirme al plan» → 45_GrupoChat; enlace vencido, revocado o de un plan borrado = «Este enlace ya no sirve». Se abre desde `https://{host de la API}/plan#codigo=…` o `wherever://plan/{codigo}`, solo con sesión | ninguno | release | nv-75 |
| `PendingReviewsRoute` | Por reseñar (77_ResPend) | ninguno | release | nv-32 |
| `MyReviewsRoute` | Mis reseñas, eliminar con Deshacer (79_MisRes) | ninguno | release | nv-32 |
| `CouponsRoute` | Mis cupones: Disponibles y Usados (29_Cupones) | ninguno | release | nv-29 |
| `CouponDetailRoute(id)` | Detalle del cupón con código de canje, Reservar y Ver lugar (47_DetCupon) | ninguno | release | nv-29 |
| `ReviewFormRoute(checkinId, placeId, placeName, day, reviewId)` | Reseñar o editar: 68_PostVisita, 78_ResCom y 69_Publicado | ninguno (fotos con el selector del sistema) | release | nv-32 |
| `PlaceReviewsRoute(placeId, placeName)` | Reseñas del lugar con filtros, Útil y Reportar (80_ResLugar) | ninguno | release | nv-32 |
| `AlbumRoute(byPlan)` | Recuerdos: Todas, Por plan y vacío (73_Album, 74_RecPlan, 76_RecVacio); `byPlan` abre en «Por plan» al crear el recuerdo desde el plan | ninguno | release | nv-31, nv-83 |
| `CameraRoute(placeId, placeName, planId)` | Tomar una postal (71_Camara), cámara del sistema o galería | cámara (en contexto, al tocar el disparador; sin ella, galería) | release | nv-31 |
| `PostcardEditorRoute(source, placeId, placeName, planId, date)` | Tu postal: estilo, texto, guardar y compartir (72_Postal) | ninguno | release | nv-31 |
| `PostcardRoute(id)` | Postal con lugar y plan, compartir, descargar y eliminar (75_PostalVer) | ninguno | release | nv-31 |
| `CreateMomentRoute(postcardId)` | Nuevo momento: Foto, Plan (pronto) y Reseña (70_CrearPub) | ninguno | release | nv-31 |
| `NewPasswordRoute(email)` | Nueva contraseña con el código del correo (desde 03_Recuperar) | ninguno | release | nv-08, nv-58 |
| `SearchRoute(query)` | Buscar: lugares, personas y planes; recientes, ideas y sin resultados | ninguno | release | nv-19 |
| `SemanticSearchRoute(query)` | 120 Buscar por significado: frase libre con `GET /lugares/semantica`, «Por nombre» vuelve a 19_Buscar | ninguno | release | nv-89 |
| `FavoritesRoute` | Mis favoritos | ninguno | release | nv-47 |
| `BadgesRoute` | Insignias: nivel, puntos, ganadas y por desbloquear | ninguno | release | nv-14 |
| `CreatePlanRoute(phrase)` | Crear plan con IA: IAPalabra, 17_AjustaPlan y Generando 1/4 a 4/4; luego el plan propuesto (Guardar u Otra idea) | ubicación aproximada (obligatoria para generar) | release | nv-48, nv-23 |
| `PlanRoute(id)` | Plan: 39_Plan con resumen y paradas, hoja 40_Cambiar y 41_AgregarParada; sin red, el paquete guardado (89_SinConexion) | ninguno | release | nv-48, nv-24, nv-81 |
| `PlanMapRoute(id, full)` | 13_Mapa (paradas numeradas y traslados reales; Cómo llegar a la primera → 15_Llegar) y 14_MapaFull (`full = true`: totales, Ver pasos → 15_Llegar e Iniciar ruta → 18_Navegando) | ninguno | release | nv-30 |
| `PlanArriveRoute(id, stopId)` | 15_Llegar: ruta desde mi ubicación a una parada (`GET /geo/ruta`), pestañas A pie / Coche / Bus, hora de llegada, pasos e Iniciar ruta | ubicación aproximada (precisa al tocar Iniciar ruta) | release | nv-30 |
| `PlanNavigateRoute(id, stopId, mode, trip)` | 18_Navegando: instrucción siguiente, Luego, recentrar, ver toda la ruta, recalcula al salirse del trazo y «Llegué» → `ArrivalRoute`. Con `trip = true` (modo plan, nv-94): «Parada N de M», todas las paradas desde `stopId`, «Siguiente parada», vuelta de 26_CheckinOk al tramo siguiente y «Terminar plan» → 39_Plan | ubicación precisa, pedida al tocar Iniciar ruta o Empezar; sin ella, aproximada | release | nv-30, nv-94 |
| `PlanTripRoute(id)` | Tu recorrido: «Iniciar plan» de 39_Plan; todos los tramos (tú → 1 → 2 → …) con `GET /geo/ruta` uno por par, total y por tramo, pestañas A pie / Coche / Bus y Empezar → `PlanNavigateRoute(trip = true)` | ubicación aproximada (precisa al tocar Empezar) | release | nv-94 |
| `PlanBookingRoute(id, book)` | Reserva del plan: «Reservar el plan» de 39_Plan (`book = true`, solo el dueño) y «Reservar» de 45_GrupoChat; resumen por parada (reservada, apartada con «Pagar anticipo» → `PaymentRoute`, ya reservada, sin cupo, fuera de horario, no acepta reservas o no se pudo) | ninguno | release | nv-69 |
| `ManualPlanRoute` | CrearPlan: plan a mano (desde 17_AjustaPlan y la hoja 15_Crear) | ninguno | release | nv-24 |
| `ArrivalRoute(placeId, placeName, planId, nextName, nextMinutes)` | «Ya llegué»: check-in por ubicación o código del mostrador y 26_CheckinOk; se abre desde una parada del plan, 26_DetReserva o 33_Detalle (sin plan) | ubicación aproximada o cámara, al tocar | release | nv-30, nv-71 |
| `NotificationsRoute` | Avisos: lista, filtros, marcar leídas y borrar | ninguno | release | nv-52 |
| `ReserveRoute(placeId, placeName, couponTitle)` | Reservar: día, personas, turno, nota y resumen; con `couponTitle` (desde 47_DetCupon) recuerda canjear el cupón en el mostrador | ninguno | release | nv-54, nv-101 |
| `ReservationRoute(id)` | Reserva: código, detalle, calendario, cambiar hora y cancelar; el día de la reserva, «Registrar llegada» → `ArrivalRoute`; sin red, la reserva del paquete guardado solo para consultar; con la llegada registrada, «Llegada registrada» y el día de la reserva se refresca cada 15 s | ninguno | release | nv-54, nv-71, nv-81, nv-101 |
| `PaymentRoute(reservationId)` | 35_Pasarela (total, negocio, fecha, aviso de seguridad y PaymentSheet de Stripe) y 36_PagoError (Intentar con otra tarjeta, Volver a mi reservación) en la misma ruta; al confirmar abre `ReservationRoute` (23_Confirmacion) | ninguno | release | nv-68 |
| `MyReservationsRoute` | Mis reservas: próximas y pasadas | ninguno | release | nv-54 |
| `FriendsRoute` | Amigos: lista, solicitudes recibidas y enviadas | ninguno | release | nv-53 |
| `MyGroupsRoute` | Mis grupos: grupos por actividad, aceptar o rechazar la invitación | ninguno | release | nv-25 |
| `GroupChatRoute(id)` | Chat del grupo con plan fijado, envío optimista y lectura sin red; el autor de una cuenta borrada sale como «Usuario de Wherever» con avatar genérico | ninguno | release | nv-25, nv-92 |
| `MeetingPointRoute(id)` | 47_PuntoMedio: compartir mi ubicación aproximada, puntos medios sugeridos en el mapa, fijar el punto y cuánto tarda cada quien | ubicación aproximada (en contexto, opcional) | release | nv-25 |
| `ExploreMapRoute` | 32_ExpMapa: lugares en el mapa (osmdroid), Buscar en esta zona, filtros, Ver detalle y A mi plan | ubicación aproximada (opcional, solo para centrar) | release | nv-21 |
| `StoryRoute(authorId)` | Visor de historias de amigos (24 h), con avance automático y «Ver publicación» | ninguno | release | nv-17 |
| `GroupRoute(id)` | 46_Grupo: integrantes, plan, votaciones y La vaca; el organizador invita, renombra y saca | ninguno | release | nv-25 |
| `VoteRoute(id)` | 48_Votar: votaciones del grupo, un voto por persona y cierre del organizador; el organizador ve «Proponer votación». Se abre desde 46_Grupo y desde «Falta tu voto» de 11_InicioAmigos; se relee al volver | ninguno | release | nv-25, nv-76 |
| `CreateVoteRoute(id)` | Proponer votación (solo el organizador): parada, el lugar actual más 1 o 2 alternativas y cuándo cierra (30 min, 2 h, 1 día o 3 días); al abrirla vuelve a 48_Votar | ninguno | release | nv-76 |
| `CreateGroupRoute(planId, groupId, fromPlan)` | 43_CrearGrupo: grupo del plan con hasta 11 amigos, o invitar a más (`groupId`). Sin `planId` («Nuevo grupo» de 44_MisGrupos) primero se elige el plan; si el plan ya tiene grupo invita a ese o lleva al grupo (D-25g). `fromPlan` = «Invitar amigos» de 39_Plan: invitar al plan sin nombre de grupo; sin amigos va a `AddFriendRoute` (D-25h) | ninguno | release | nv-25 |
| `InvitePlanRoute(personId, personName, conversationId)` | InvitarPlan: invitar a un amigo a uno de mis próximos planes con `POST /planes/{id}/invitaciones`; desde ChatAmigo el plan queda compartido en el chat | ninguno | release | nv-25, nv-75 |
| `DirectChatRoute(personId, personName)` | ChatAmigo: chat 1 a 1 con un amigo, Invitar a un plan y tarjeta del plan con su invitación; si escribir da 404 (cuenta borrada) el campo se cambia por un aviso | ninguno | release | nv-25, nv-92 |
| `MessagesRoute` | Mensajes: conversaciones con amigos (vista previa y no leídos), desde el botón junto a la campana de Inicio; 24_Amigos abre ChatAmigo con la burbuja de cada amigo | ninguno | release | nv-93 |
| `VacaRoute(id)` | La Vaca virtual del grupo: total, quién pagó y quién debe a quién (28_Vaca y variantes) | ninguno | release | nv-26 |
| `AddExpenseRoute(id, mode, expenseId)` | Agregar gasto en partes iguales o personalizado (45_AgregarGasto); con `expenseId` lo edita o borra quien lo capturó o el organizador | ninguno | release | nv-26, nv-82 |
| `MyDebtsRoute` | Mis cuentas: lo que debo y me deben en todos mis grupos, pendientes o pagadas; toca para abrir la vaca | ninguno | release | nv-82 |
| `AddFriendRoute` | Agregar amigos: buscar, código, sugerencias y mi usuario | ninguno | release | nv-53 |
| `MyCodeRoute(scan)` | Mi código: QR para que me agreguen y Escanear (cámara del lector ZXing) | cámara, solo al escanear y en contexto | release | nv-20 |
| `PersonRoute(id)` | 26_PerfilAmigo: perfil de otra persona con su acción, descripción, contadores, insignias destacadas (abren la hoja con todas las ganadas) y pestañas Momentos, Planes y Reseñas; privado = candado sin pedir listas; 404 = «Persona no encontrada» | ninguno | release | nv-53, nv-92, nv-77 |
| `MyPlansRoute` | Mis planes (próximos, guardados y pasados) | ninguno | release | nv-48 |
| `ProfileRoute` | Perfil | ninguno | release | nv-14 |
| `EditProfileRoute` | 84_DatosPers: nombre, correo, teléfono (hoja con lada y número), ciudad, foto y eliminar la cuenta | ninguno | release | nv-14, nv-80 |
| `ProfileEditorRoute` | 82_EditarPerfil: nombre, usuario, bio, gustos y privacidad social | ninguno | release | nv-14 |
| `SettingsRoute` | Ajustes | ninguno | release | nv-13 |
| `BusinessOnboardingRoute` | Alta del negocio: registro, ubicación, operación, verificación y solicitud enviada (43 a 47) | ubicación aproximada al tocar «Estoy en mi negocio» | release | nv-34 |
| `BusinessHomeRoute` | Modo negocio: entra con `POST /usuarios/yo/modo` y abre el Panel del negocio activo (barra interna Panel, Reservas, Cupones, Reseñas y Negocio) | ninguno | release | nv-35 |
| `BusinessPanelDestination` (interna) | 48_NegPanel | ninguno | release | nv-35 |
| `BusinessStatsDestination` (interna) | 56_NegStats y reporte mensual PDF (Descargas, sin permisos) | ninguno | release | nv-35 |
| `BusinessReservationsDestination` (interna) | 49_NegReservas: Hoy, Próximas, Pasadas, acciones y cerrar horarios | ninguno | release | nv-35 |
| `BusinessCheckinDestination(code)` (interna) | 50_NegCheckin por código escrito (QR en D-35a) | ninguno | release | nv-35 |
| `BusinessCouponsDestination` (interna) | 53_NegCupones: Activos, Programados y Terminados con interruptor | ninguno | release | nv-37 |
| `BusinessCouponFormDestination` (interna) | 54_NegCrear: nuevo cupón con vista previa y título sugerido por IA | ninguno | release | nv-37 |
| `BusinessCapacityDestination` (interna) | 55_NegHoras: ocupación por hora, cupo y duración del turno | ninguno | release | nv-37 |
| `BusinessReviewsDestination` (interna) | 51_NegResenas: Sello, resumen por mes o trimestre y reseñas | ninguno | release | nv-36 |
| `BusinessReplyDestination(reviewId, rating, comment, author, createdAt, currentReply, progress)` (interna) | 52_NegResp: respuesta rápida, sugerencia con IA y publicar | ninguno | release | nv-36 |
| `BusinessMomentsDestination` (interna) | NegMomentos: Nuevos y Destacados con Agradecer y Destacar | ninguno | release | nv-36 |
| `BusinessProfileDestination` (interna) | 58_NegPerfil: datos, fotos, cobros, recibir reservaciones, pausa, volver a explorar, cerrar sesión y eliminar | ninguno | release | nv-38 |
| `BusinessDataDestination` (interna) | Datos y horario: descripción, teléfono y horario (`PATCH` con `If-Match`) | ninguno | release | nv-38 |
| `BusinessGalleryDestination` (interna) | 87_NegGaleria y hoja 88_NegAgregarFoto (cámara con `TakePicture` o Photo Picker) | ninguno | release | nv-38 |
| `BusinessPaymentsDestination` (interna) | 57_NegCobros: saldo, depósitos y conectar cobros (navegador) | ninguno | release | nv-38 |
| `BusinessChargesDestination` (interna) | Cobros de reservas desde 57: anticipo, reembolsos, comisión y neto, con filtros de periodo y estado | ninguno | release | nv-73 |
| `BusinessBankDestination(lastFour)` (interna) | 89_NegBanco: titular y CLABE | ninguno | release | nv-38 |
| `BusinessTaxDestination(complete)` (interna) | 90_NegFiscal: RFC, razón social, régimen, uso CFDI y C.P. | ninguno | release | nv-38 |
| `SessionsRoute` | Sesiones abiertas | ninguno | release | nv-13 |
| `PrivacyRoute` | Privacidad | ninguno | release | nv-15 |
| `ChangePasswordRoute` | Cambiar contraseña | ninguno | release | nv-51 |
| `ChangeEmailRoute` | Cambiar correo | ninguno | release | nv-51 |
| `FindFriendsRoute` | 07_EncuentraAmigos: amigos entre mis contactos (`POST /personas/contactos`) | ninguno | release | nv-20 |
| `HelpRoute` | Ayuda: preguntas frecuentes, contacto y reportar un problema | ninguno | release | nv-33 |
| `MyDataRoute` | Mis datos: descargar copia y borrar historial | ninguno | release | nv-51 |
| `DeleteAccountRoute` | Eliminar cuenta: se borra al momento (204 → Bienvenida); con reservaciones próximas en un negocio propio (409 `reservas_futuras`) ofrece ir al negocio | ninguno | release | nv-15, nv-92 |
| `GroupAdminRoute(id)` | 119 Administrar grupo: nombre, integrantes, «Agregar» y «Eliminar grupo»; solo el organizador | ninguno | release | nv-88 |
| `NotificationChannelsRoute` | 121 Avisos por canal: push de planes y amigos, recordatorios, promociones por correo y «Quitar mi teléfono» | ninguno | release | nv-90 |
| `PlaceMenuRoute(placeId, placeName)` | 112 Menú del lugar con chips por sección y 113 Detalle de producto, desde 33_Detalle | ninguno | release | nv-85 |
| `PlacePostcardsRoute(placeId, placeName)` | Galería de postales públicas del lugar, paginada, desde «Ver todas las postales» de 33_Detalle | ninguno | release | nv-78 |
| `BusinessMenuDestination` (interna) | 114 Mi menú, desde 58_NegPerfil | ninguno | release | nv-85 |
| `BusinessDishDestination(sections)` (interna) | 115 Nuevo producto (foto con Photo Picker) | ninguno | release | nv-85 |
| `EventRoute(id)` | Detalle de un evento de Inicio y «Ver el lugar» | ninguno | release | nv-86 |
| `BusinessEventsDestination` (interna) | 116 Eventos (próximos publicados), desde 58_NegPerfil | ninguno | release | nv-86 |
| `BusinessEventFormDestination(eventId)` (interna) | 117 Nuevo evento; con `eventId` edita, cancela y borra | ninguno | release | nv-86 |
| `debug/conexion` | Estado de conexión con la API (`/health`, `/ready`). Sin implementar | ninguno | solo debug | nv-01 |

## Contratos del pago del anticipo (nv-68)

Copiados de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-01). Si cambian allá, se actualizan aquí y en `specs/nv-68`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/reservas/{id}/pago` con `Idempotency-Key` (UUID) y cuerpo vacío o `{}` (campo desconocido, p. ej. `numero` o `cvc` = 400) → `{pago_id, client_secret, monto_centavos, moneda: mxn}` para la PaymentSheet; el monto sale de la reserva; reutiliza el PaymentIntent abierto o rechazado de la reserva; la misma llave = el mismo pago; apartado vencido = 410 `apartado_vencido`; otro estado = 409 `estado_no_permite`; ya pagada = 409 `ya_pagada`; sin llave de Stripe o sin cobros activos = 503 `pagos_no_disponibles`; `idem:pago:{usuario}:{llave}`; Redis caído = 503; no se comprime | JWT consumidor dueño de la reserva | pagos 10/h por usuario | 200/400/401/403/404/409/410/429/503 | nv-60 (J5 P-22) |
| GET | `/api/v1/pagos/{id}/estado` → `{estado, reserva_estado}`; si sigue abierto más de 30 s consulta a Stripe una vez (vuelta de 3D Secure) sin volver a cobrar; ajeno = 404 | JWT consumidor dueño | global | 200/401/403/404 | nv-60 (J5 P-23) |

Uso en la app: un `Idempotency-Key` nuevo por intento («Pagar» y «Reintentar»); el estado se consulta cada 2 s, hasta 10 veces, después de cerrar la hoja con éxito. `estado` ∈ `requiere_pago`, `procesando`, `aprobado`, `rechazado`, `reembolsado_parcial`, `reembolsado` (`internal/pagos/model.go`); la reserva apartada es `bloqueada`.

## Contratos del canje y las estadísticas de cupones (nv-72)

Copiados de `docs/endpoints.md` de wherever-backend (`origin/main` `9348a67`, 2026-12-02). Si cambian allá, se actualizan aquí y en `specs/nv-72`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/negocios/{id}/cupones/validar` con `{codigo}` (6 símbolos de `23456789ABCDEFGHJKLMNPQRSTUVWXYZ`, vive 5 min) → 200 `{valido: true, cupon, repetido?}` o 409 `{valido: false, motivo}` (`ya_usado`, `vencido`, `otro_negocio`, `fuera_de_horario`, `agotado`, `no_existe`); **canjea en el acto**; el mismo código en 5 min = el mismo verde con `repetido: true` sin contar | JWT dueño del negocio | 60 cada 10 min | 200/401/403/409/429 | nv-61 (J6) |
| GET | `/api/v1/negocios/{id}/cupones/{cid}/estadisticas` (`?desde=&hasta=` opcionales, 30 días por omisión) → `{cupon_id, dias[{dia, vistas, guardados, canjes}], totales}` | JWT dueño del negocio | global | 200/401/403/404/422 | nv-61 (J6, US-097) |
| DELETE | `/api/v1/negocios/{id}/cupones/{cid}` con `If-Match` → 204; con canjes = 409 `con_canjes` (se pausa en su lugar); versión vieja = 409 | JWT dueño del negocio | global | 204/400/401/403/404/409 | nv-61 (J6) |

Uso en la app: `validar` solo se llama con «Canjear como cupón» en 50_NegCheckin, cuando el código ya se buscó y no es de una reserva de hoy (D-72a): nunca para «probar» un código. El código no se guarda ni se registra.

## Contrato de Buscar por significado (nv-89)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02).

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/lugares/semantica` con `?q=&limite=` → `{fuente, aviso?, items[tarjeta de GET /lugares sin distancia_m, con afinidad?]}`; `q` de 2 a 200 caracteres; `limite` 10 por defecto y 30 máx.; solo aprobados, del más cercano en significado (`fuente: semantica`, `afinidad` 0–1); IA de embeddings apagada, sin cupo, caída o sin vectores = motor de reglas con las palabras de `q` (`fuente: reglas`, con aviso, sin `afinidad`); vector de la frase 24 h en caché por huella; `Cache-Control: no-store` | opcional | semantica | 200/422/429 | nv-51 (A2) |

Uso en la app: busca al confirmar (teclado o chip «Por significado»), no con cada tecla; `limite` 10; con `fuente: reglas` muestra el `aviso` y los resultados; la distancia se calcula con la ubicación del momento (sin permiso no se muestra).

## Contrato de reservar todo un plan (nv-69)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-69`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/planes/{id}/reservas` con `Idempotency-Key` (UUID) y `{personas? (1–20, por omisión las del plan), nota? (≤ 140)}` → 200 `{resultados[{parada_id, negocio_id, estado, reserva?, motivo?}], anticipo_total (centavos por pagar), requieren_pago (cuántas)}`; reserva cada parada con las reglas de `POST /reservas` (candado, cupo por hora, apartado y anticipo) en el turno que contiene su llegada; `estado`: `reservada`, `pendiente` (espera el pago del anticipo, que se paga aparte con `POST /reservas/{id}/pago`), `no_acepta_reservas` (o negocio no visible, `motivo: negocio_no_disponible`), `sin_cupo`, `ya_reservada` (la parada tiene una reserva activa del plan, de cualquier integrante; sin `reserva`), `fuera_de_horario` o `no_reservada` (`motivo`: p. ej. `demasiados_apartados`, `anticipo_no_disponible`); éxito parcial; llave por parada `idem:reserva:{usuario}:{llave}:{parada_id}`: el reintento con la misma llave devuelve las mismas reservas; llave en curso = 409; sin llave = 400; correo sin verificar = 403; integrante con `ver` = 403; ajeno o borrado = 404; todas las paradas pasadas = 422; la política `reservas` cuenta una por parada que se intenta (si no alcanza, 429 sin reservar nada); Redis caído = 503 (el reintento recupera lo hecho) | JWT consumidor, dueño o integrante con `editar` | reservas 10/h por usuario, una por parada | 200/400/401/403/404/409/422/429/503 | nv-89 (J5/A4) |

Uso en la app: solo el dueño ve «Reservar el plan» (el plan sin `mi_permiso`; aunque la API también deja a un integrante con `editar`, la spec lo limita al dueño); cuerpo `{}` para usar las personas del plan; un `Idempotency-Key` nuevo por intento («Reservar el plan», «Reintentar» y «Reservar lo que falta»). La API no guarda el resultado: el resumen recuerda el último en memoria y lo pone al día con `GET /api/v1/reservas?cuando=proximas` (las reservas traen `plan_id` y `parada_id`). Cada anticipo se paga aparte con la pasarela de nv-68.

## Contrato de entrar con Google (nv-70)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-70`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/auth/google` → `{id_token, dispositivo{modelo, sistema, app_version}, fecha_nacimiento?, acepta_terminos?, version_terminos?, promociones_correo?}` → tokens (misma respuesta de login). Valida el `id_token` con las llaves de Google (`aud` = `GOOGLE_CLIENT_ID`, `iss`, `exp`, `email_verified`); cualquier falla = 401 igual. Entra por `google_id`; si no, vincula la cuenta del mismo correo (sin verificar: borra `password_hash` y cierra sus sesiones); correo ya vinculado a otro `google_id` = 409 `cuenta_vinculada`. Sin cuenta: crea solo con fecha (18+), términos aceptados y versión (201); si faltan, 422 `registro_incompleto` con los faltantes en `campos[]` y no guarda nada (D-1 camino B). Campo de más = 400. Sin `GOOGLE_CLIENT_ID` o Google caído = 503 | no | 10/min por IP (`auth_google`) | 200/201/400/401/409/422/429/503 | nv-72 (J1) |

Uso en la app: el `id_token` sale de Credential Manager («Sign in with Google») pedido con el ID de cliente OAuth **web**, el mismo que el backend tiene en `GOOGLE_CLIENT_ID` (`internal/auth/google.go` valida `aud` contra ese valor con `idtoken`). El 422 llega como `{codigo: validacion, mensaje: registro_incompleto, campos[]}` (`internal/auth/google_service.go`): la app pide fecha y términos en la hoja «Completa tu registro» y reenvía el mismo token con `version_terminos` = `BuildConfig.TERMS_VERSION` y `promociones_correo: false`. Sin datos de registro, esos campos no se mandan (`explicitNulls = false`). El token vive en memoria del ViewModel: no va a la ruta, a Room, a preferencias ni a los logs.

## Contrato de la lista de conversaciones (nv-93)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-93`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/conversaciones` → `{items[{id, otro{id, nombre, nombre_usuario?, foto_url?} o null, ultimo_mensaje{texto, autor_id?, eliminado, creado_en} o null, no_leidos, creada_en}]}` con al menos un mensaje, la más reciente primero (hasta 100), `no_leidos` = mensajes de la otra persona después de `leido_hasta`; sin las de personas bloqueadas en cualquier sentido; `otro: null` si la otra cuenta ya no está activa | JWT, cuenta activa | global | 200/401/403 | nv-87 (J2) |

Uso en la app: «Mensajes» lista las conversaciones y el botón de Inicio suma `no_leidos`; los dos se piden al volver a primer plano, sin sondeo. Con una cuenta borrada (`otro` sin `id`, nombre «Usuario de Wherever») o `otro: null` («Cuenta eliminada») la fila lleva avatar genérico, sin vista previa, y no abre nada (ChatAmigo se abre por persona con `POST /conversaciones`). Un mensaje borrado se ve como «Mensaje eliminado».

Convención: rutas tipadas (`@Serializable`, en `navigation/Routes.kt`), sin parámetros sensibles (nunca tokens ni códigos). `email` en `CheckEmailRoute` y `NewPasswordRoute` es un dato personal: vive solo en la pila de navegación y se muestra enmascarado.

## Contrato de administrar grupo (nv-88)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-88`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| DELETE | `/api/v1/grupos/{id}` con `If-Match` → disuelve el grupo (borrado lógico) y su enlace; los integrantes dejan de ver el plan (404), que sigue siendo del dueño; saldos de La Vaca sin liquidar = 409 `saldos_pendientes` | JWT, organizador (integrante = 403) | global | 204/400/401/403/404/409 | nv-69 (J3) |

## Contrato de avisos por canal y teléfono (nv-90)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-90`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| PATCH | `/api/v1/usuarios/yo/preferencias` → parcial `{movilidad_default, tema, unidades, horario_silencioso{desde, hasta}, notificaciones{reservas, cupones, grupos, resenas, promociones, social, recordatorios_plan}}`; `reservas: false` = 422; `social` (me gusta, comentarios, «útil» y momentos) y `recordatorios_plan` (hora de salir) ausentes = encendidos; un tipo apagado no se guarda ni se envía (nv-86) | JWT, dueño | global | 200/400/401/422 | nv-05 (A1), nv-86 |
| PATCH | `/api/v1/usuarios/yo/privacidad` → parcial `{ubicacion, aprendizaje_personalizado, estado_animo, datos_sensibles, datos_uso, buscable_por_telefono, buscable_por_usuario, promociones_correo, version_terminos}`; `buscable_por_usuario` (nv-34) nace encendido; acepta `social{actividad (amigos por omisión, todos, nadie), compartir_resenas, compartir_planes, compartir_postales, en_sugerencias, solicitudes (cualquiera por omisión, codigo)}` parcial; ausentes = valores por omisión; la respuesta trae `social` completo (nv-82) | JWT, dueño | global | 200/400/401/422 | nv-05 (A1), nv-34 (J2), nv-82 |

## Contrato de opciones de un mensaje (nv-87)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-87`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| PUT | `/api/v1/conversaciones/{id}/mensajes/{mid}/reacciones` con `{emoji}` (lista fija de nv-57; `null` la quita) → mensaje | JWT, participante con amistad aceptada, cuenta activa | global | 200/400/401/403/404/422 | nv-87 (J2) |
| DELETE | `/api/v1/conversaciones/{id}/mensajes/{mid}` → vacía texto, adjunto y reacciones (no guarda lo borrado); repetir = 204; mensaje de la otra persona = 404; vacía la vista previa si era ese | JWT, autor, cuenta activa | global | 204/401/403/404 | nv-87 (J2) |
| PUT | `/api/v1/grupos/{id}/mensajes/{mid}/reacciones` con `{emoji}` (uno de 👍 ❤️ 😂 😮 😢 🎉; `null` la quita) → mensaje; una por persona y mensaje, se reemplaza; mensaje borrado, del sistema o de otro grupo = 404 | JWT, integrante confirmado, cuenta activa | global | 200/400/401/403/404/422 | nv-57 (J3) |
| DELETE | `/api/v1/grupos/{id}/mensajes/{mid}` → vacía texto y reacciones y pone `eliminado_en` (no se guarda lo borrado); repetir = 204; mensaje de otra persona = 404; limpia `ultimo_mensaje` si era ese | JWT, autor, cuenta activa | global | 204/401/403/404 | nv-57 (J3) |

## Contrato de menú del negocio (nv-85)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-85`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/lugares/{id}/menu` con `?q=&seccion=` → `{secciones[{nombre, platillos[{id, nombre, descripcion, precio, etiquetas, foto_url}]}]}` en el orden del dueño; solo negocios `aprobado` (404); oculta `disponible=false`; `q` de 2 a 60 usa `ix_menu_texto` (español, sin acentos); sin paginar | no | global | 200/404/422 | nv-56 (A5 §2) |
| POST | `/api/v1/negocios/{id}/menu` con `{seccion (≤ 30), nombre (≤ 60), descripcion? (≤ 140), precio (pesos, 0–100 000), etiquetas? (vegetariano, picante, sin_gluten), imagen_id? (publicada por nv-45 de la persona), disponible? (true), orden?}` → 201 `{id, seccion, nombre, descripcion, precio, etiquetas, foto_url, disponible, orden, version, actualizado_en}`; hasta 200 platillos (409 `limite_menu`) | JWT dueño | global | 201/401/403/404/409/422/503 | nv-56 (A5 §2) |

## Contrato de amigos y postales del lugar (nv-78)

Copiado de `docs/endpoints.md` de wherever-backend (`main`, 2026-12-06). Si cambia allá, se actualiza aquí y en `specs/nv-78`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/lugares/{id}/amigos` → `{total, amigos[{id, nombre, nombre_usuario, foto_url}], degradado}`; mis amigos (aceptados en Mongo) con un plan activo que incluye el negocio, según Neo4j; `amigos` muestra hasta 3; negocio no público o id mal formado = 404; Neo4j caído o lento (3 s) = `total: 0` con `degradado: true`; `Cache-Control: no-store`; sin quien no comparte planes u oculta su actividad (nv-82) | JWT | global | 200/401/403/404 | nv-53 (J2), nv-82 |
| GET | `/api/v1/lugares/{id}/postales` con `?cursor=&limite=` → `PageResult[postal]` públicas y listas del negocio con `autor{id, nombre_usuario, foto_url}`; sin cuentas no activas y, con sesión, sin personas bloqueadas; negocio no aprobado = 404; sin las de quien tiene `compartir_postales: false` o `actividad: nadie`, salvo para la autora (nv-82) | opcional | global | 200/404/422 | nv-63 (J8), nv-82 |

Uso en la app: 33_Detalle muestra hasta 3 avatares y el total; sin amigos, `degradado` o con error el bloque no aparece. La tira enseña 6 postales y «Ver todas las postales» abre la galería (20 por página, «Ver más postales»). Una postal sin `imagen_url` no se dibuja.

## Contrato de eventos del negocio (nv-86)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-02). Si cambia allá, se actualiza aquí y en `specs/nv-86`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/eventos/{id}` → evento con `ETag`; borrador, cancelado o en revisión solo para quien puede editarlo (sesión opcional); para los demás e id mal formado = 404 | no (sesión opcional) | global | 200/404/429 | nv-65 (A2) |
| POST | `/api/v1/eventos` con `{titulo, tipo, descripcion?, negocio_id?, ubicacion{lat, lng}, direccion, inicio, fin, precio, foto_url?, estado?}` → 201 con `Location` y `ETag`; comerciante: `negocio_id` propio, aprobado, sin pausa ni baja (si no, 403); administrador: `negocio_id` opcional; `fin > inicio`, inicio desde hace 1 h hasta 180 días, hasta 30 días de duración; `foto_url` solo de `IMAGENES_URL`; texto rechazado por moderación = 422, dudoso = `en_revision` y a la cola; con la guardia de IA el modelo modera el texto (sin ella, todo va a revisión) | JWT, administrador o comerciante | 10 por día por usuario | 201/400/401/403/422/429 | nv-65, nv-101 (A2) |
| PATCH | `/api/v1/eventos/{id}` con `If-Match` y cuerpo parcial (sin `negocio_id`) → evento; `estado: cancelado` cancela y un cancelado no se reabre (409); sin `If-Match` = 400; versión vieja = 409 | JWT, quien lo creó, dueño del negocio o administrador (otro = 403) | global | 200/400/401/403/404/409/422/429 | nv-65 (A2) |
| DELETE | `/api/v1/eventos/{id}` con `If-Match` → borrado físico; sin `If-Match` = 400; versión vieja = 409 | JWT, quien lo creó, dueño del negocio o administrador (otro = 403) | global | 204/400/401/403/404/409/429 | nv-65 (A2) |

## Contrato de mis deudas y editar o borrar gastos (nv-82)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-82`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/vaca/mis-deudas?estado=pendiente\|pagada` → `{debo, me_deben, total_debo, total_me_deben}`; cada deuda con `grupo_id`, `deudor` y `acreedor` (`usuario_id`, `nombre`), `monto_centavos` y `estado` | JWT | global | 200/400/401 | nv-58 |
| PATCH | `/api/v1/gastos/{id}` con `If-Match: "<version>"` y el cuerpo parcial (`monto_centavos`, `concepto`, `descripcion`, `pagado_por`, `dividir_entre`, `division`, `montos_personalizados`, `confirmar`) → el gasto con su nueva `version` | JWT, quien lo capturó u organizador (otro = 403) | global | 200/400/401/403/404/409/412 | nv-58 |
| DELETE | `/api/v1/gastos/{id}?confirmar=` con `If-Match` → 204 | JWT, quien lo capturó u organizador (otro = 403) | global | 204/401/403/404/409 | nv-58 |

Uso en la app: versión vieja = 409 «el gasto cambió», la app recarga el gasto; si el grupo ya tiene deudas pagadas y falta `confirmar`, 409 `deudas_pagadas: …` y la app pide confirmar antes de repetir con `confirmar=true`. Solo quien capturó el gasto o el organizador ven la fila como editable.

## Contrato del recuerdo del plan y editar o borrar momentos y postales (nv-83)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-83`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/planes/{id}/recuerdo` → el recuerdo propio del plan; sin recuerdo o plan ajeno = 404 | JWT, dueño o integrante confirmado | global | 200/401/403/404 | nv-63 (J8) |
| POST | `/api/v1/planes/{id}/recuerdo` con `{tarjeta_imagen_id?}` → 201 nuevo o 200 al regenerar (reemplaza la copia); solo planes pasados (si no, 422 `plan`: «el plan aún no ha pasado»); copia paradas, postales propias del plan y costo en centavos | JWT, dueño o integrante confirmado | global | 200/201/401/403/404/422 | nv-63 (J8) |
| DELETE | `/api/v1/recuerdos/{id}` → 204; las postales se quedan; ajeno o repetido = 404 | JWT, dueño | global | 204/401/403/404 | nv-63 (J8) |
| PATCH | `/api/v1/momentos/{id}` con `If-Match` y `{texto?, etiquetados[]?, visibilidad?}` → el momento; texto nuevo vuelve a moderarse | JWT, autor | global | 200/400/401/403/404/409/422 | nv-63 (J8) |
| DELETE | `/api/v1/momentos/{id}` con `If-Match` → 204; la postal se queda | JWT, autor | global | 204/400/401/403/404/409 | nv-63 (J8) |
| PATCH | `/api/v1/postales/{id}` con `If-Match` y `{imagen_id?, estilo?, texto?, visibilidad?}` → la postal; cambiar el estilo es subir otra imagen y mandar su id; texto nuevo vuelve a moderarse; versión vieja = 409 | JWT, dueño | global | 200/400/401/403/404/409/422 | nv-63 (J8) |

Uso en la app: el plan pasado ofrece «Crear recuerdo» (o «Actualizar recuerdo» si `GET` lo encuentra) y abre 74_RecPlan; «Borrar recuerdo» en cada tarjeta de 74_RecPlan. 17_PostDetalle propio: «Editar texto» y «Borrar» con la `version` del momento en `If-Match`. 75_PostalVer: «Editar texto» con la `version` de la postal; el estilo no se cambia (D-83a).

## Contrato de autocompletar, conteo de filtros, borrar vistos y buscar en favoritos (nv-84)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-84`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/lugares/autocompletar` con `?q=&limite=` → `{items[{id, slug, nombre, categoria}]}`; `q` de 2 letras o más (hasta 60), sin acentos ni mayúsculas; una palabra del nombre empieza con `q`; `limite` 8 por defecto, máx. 20; solo aprobados | no | global | 200/422 | nv-22 (A2) |
| GET | `/api/v1/lugares/conteo` con los filtros de `GET /lugares` y `?lat=&lng=&radio_m=` → `{total, exacto}`; cuenta hasta 1000 (`exacto: false` = «1000+»); `orden`, `cursor` o `limite` = 400 | opcional | global | 200/400/401/403/422/429/503 | nv-66 (A2), nv-85 |
| DELETE | `/api/v1/lugares/recientes` → 204; borra todas las vistas de la persona (no toca búsquedas) | JWT | global | 204/401/403/429 | nv-66 (A2) |
| GET | `/api/v1/favoritos/buscar` con `?q=&tipo=` → `{items[favorito]}`; prefijo del nombre sin acentos, `q` de 2 a 60 | JWT consumidor | global | 200/401/403/422 | nv-54 (A3) |

Uso en la app: 19_Buscar (Lugares) pide sugerencias 300 ms después de la última tecla, desde 2 letras, y las muestra arriba de los resultados aunque también estén en ellos (D-84d); tocar una abre la ficha. «Filtros» en Explorar abre 31_Filtros: al abrir y en cada cambio (300 ms) cuenta con los filtros armados, la ubicación y el radio de la lista; «Ver N lugares» los aplica. Con texto escrito no se cuenta (la lista viene de `GET /lugares/buscar`). «Borrar vistos» está junto a «Vistos recientemente» de Explorar (D-84a). 35_Favoritos busca desde 2 letras con `tipo=negocio`.

## Contrato de cupo por hora, cobros, documentos e insignia del Sello (nv-73)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-73`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/negocios/{id}/cupo` → `{negocio_id, capacidad_por_horario, turno_minutos, version, dias[{dia, horas[{hora, lugares, afluencia}]}]}`; `dia` 0 = domingo; `afluencia` `poco`/`moderado`/`pico` o nula; solo horas dentro del horario | JWT, dueño | global | 200/401/403/404 | nv-88 |
| PUT | `/api/v1/negocios/{id}/cupo` con `If-Match` y `{cupo_por_hora[{dia, hora, lugares}]}` → la tabla nueva; la lista completa reemplaza a la anterior; `lugares` de 0 a 500 (0 = sin reservas); solo `aprobado` o `pausado` y versión vieja = 409 | JWT, dueño | global | 200/400/401/403/404/409/422 | nv-88 |
| GET | `/api/v1/negocios/{id}/cobros` con `?cursor=&limite=&desde=&hasta=&estado=` → `{items[{pago_id, reserva_id, fecha_reserva, fecha_cobro, anticipo, reembolsos, comision, neto, estado, tarjeta{marca, ultimos4}}], siguiente_cursor, limite, totales{pagos, anticipo, reembolsos, comision, neto}}`; montos en centavos; `totales` = solo pagos cobrados del rango; `estado` fuera de la lista = 422 | JWT, dueño | global | 200/401/403/404/422 | nv-93 |
| GET | `/api/v1/negocios/{id}/documentos` → `{items[{tipo, subido_en, estado, borrar_despues_de?}]}`; solo metadatos, el archivo no se descarga | JWT, dueño | global | 200/401/403/404 | nv-55 |
| GET | `/api/v1/negocios/{id}/sello/insignia?formato=svg` → `image/svg+xml`; sin Sello vigente = 404; otro `formato` = 422 | JWT, dueño | global | 200/401/403/404/422 | nv-76 (A5) |

Uso en la app: 55_NegHoras muestra «Lugares por hora» del día de la semana de la fecha elegida (D-73a) con su afluencia y lo guarda con la `version` en `If-Match`; un 409 avisa y recarga. 57 abre «Cobros» (`BusinessChargesDestination`, D-73b) con periodo (todo, 7 días, este mes, mes pasado; fechas de la Ciudad de México), estado y «Ver más cobros» de 20 en 20. 58_NegPerfil muestra la tarjeta «Documentos». 51_NegResenas con Sello ofrece «Descargar insignia»: el SVG queda en Descargas como `wherever-sello.svg` (D-73c).

## Contrato de lo social de los planes y «Ya no voy» (nv-74)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-74`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/planes/amigos` con `?cursor=&limite=` (20, máx. 50) → `PageResult` de planes de amistades con `me_gusta_total`, `comentarios_total` y `yo{apuntado, me_gusta}` | JWT | global | 200/401 | nv-69 |
| PUT | `/api/v1/planes/{id}/me-gusta` → 204; idempotente; plan que no veo = 404 | JWT, cuenta activa | social 60/h | 204/401/403/404/429 | nv-83 (A4) |
| DELETE | `/api/v1/planes/{id}/me-gusta` → 204; idempotente | JWT, cuenta activa | social 60/h | 204/401/403/404/429 | nv-83 (A4) |
| GET | `/api/v1/planes/{id}/comentarios` con `?cursor=&limite=` → como el de momentos | JWT, cuenta activa | global | 200/401/403/404/422 | nv-83 (A4) |
| POST | `/api/v1/planes/{id}/comentarios` con `{texto, padre_id?}` → comentario; pasa por moderación | JWT, cuenta activa | social 60/h | 201/400/401/403/404/422/429 | nv-83 (A4) |
| GET | `/api/v1/planes/{id}/reacciones` con `?pestana=todos\|me_gusta\|van` → `{totales, personas[{…, relacion, me_gusta, va}]}`; `van` son los confirmados sin el dueño | JWT, cuenta activa | global | 200/401/403/404/422 | nv-83 (A4) |
| DELETE | `/api/v1/planes/{id}/me-apunto` → 204, sale del grupo del plan; el organizador = 409; sin estar en el grupo = 404 | JWT, integrante | global | 204/401/403/404/409 | nv-69 (J3/A4) |

Uso en la app: 29_PlanAmigo y 39_Plan muestran me gusta, comentarios y 13_Reacciones con los mismos componentes que 17_PostDetalle (`MomentSocialApi` con `{tipo}` = `momentos` o `planes`). `GET /planes/{id}` no dice si yo di me gusta ni si voy: se lee de `reacciones?pestana=todos`, donde la API me marca con `relacion: yo` (D-74a). Quien va ve «Ya no voy» con confirmación; 409 explica que el organizador disuelve el plan. Inicio pagina los planes de amigos con «Ver más planes».

## Contrato de invitar, compartir y unirse por enlace (nv-75)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-75`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/planes/{id}/invitaciones` con `{usuarios[ids]}` (al menos 1) → grupo; crea el grupo del plan si no existe | JWT, dueño del plan | 30 por hora | 200/400/401/403/404/409/422/429 | nv-37 (A4) |
| POST | `/api/v1/planes/{id}/compartir` con `{permiso?}` → `{codigo, enlace, grupo_id, vence_en, permiso}`; `enlace` = `{APP_LINK_BASE}/plan#codigo=…`; vence en 7 días y revoca el anterior | JWT, dueño del plan | global | 201/401/403/404 | nv-38 (J3/A4) |
| DELETE | `/api/v1/planes/{id}/compartir` → 204, revoca el enlace; sin enlace = 404 | JWT, dueño del plan | global | 204/401/403/404 | nv-38 (J3/A4) |
| POST | `/api/v1/planes/compartidos` con `{codigo}` → `{nombre, fecha, personas, movilidad, costo_por_persona, paradas[{lugar?, llega, minutos}], cupo{max, ocupados}, vence_en}`; inexistente, revocado, vencido o plan borrado = el mismo 404 | no | 30 por minuto por IP | 200/400/404/422/429 | nv-38 (J3/A4) |
| POST | `/api/v1/grupos/unirse` con `{codigo}` → grupo; entra confirmado; si ya estaba, lo devuelve igual; revocado o plan borrado = 404, vencido = 410, sin cupo = 409 | JWT | 30 por hora | 200/400/401/403/404/409/410/422/429 | nv-38 (J3) |

Uso en la app: el icono Compartir de 39_Plan abre 42_Compartir con el enlace, «Compartir enlace», «Copiar enlace» y «Dejar de compartir» (con confirmación). El enlace se crea al abrir la hoja la primera vez y se reusa mientras la pantalla siga abierta, porque crear otro revoca el anterior y la API no dice si el plan ya tiene uno (D-75a). En staging `APP_LINK_BASE` es el host de la API, así que la app registra ese host con ruta `/plan` (sacado de `API_BASE_URL`) y `wherever://plan`, con `autoVerify` en `false` (D-75b). El código va solo en el cuerpo; nunca en la ruta ni en los logs.

## Contrato del perfil de otra persona (nv-77)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-05). Si cambia allá, se actualiza aquí y en `specs/nv-77`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/personas/{id}` → `{…, descripcion, relacion, nivel, contadores{planes, amigos, resenas}, insignias_destacadas[{id, nombre, ganada_en}], insignias_total}`; contadores en `null` si su `actividad` no deja ver a quien mira, y `planes` o `resenas` en `null` con `compartir_planes` o `compartir_resenas` apagado; inexistente, propia o con bloqueo = el mismo 404 | JWT | 120 por hora | 200/401/403/404/422/429/503 | nv-70, nv-81, nv-82 |
| GET | `/api/v1/personas/{id}/insignias` → `{insignias[{id, nombre, ganada_en}]}` solo las ganadas | JWT | 120 por hora (perfil) | 200/401/403/404/422/429/503 | nv-78, nv-82 |
| GET | `/api/v1/personas/{id}/momentos` con `?cursor=` → `PageResult[momento]` como `GET /momentos/feed`; vacía según privacidad | JWT, cuenta activa | 120 por hora (perfil) | 200/401/403/404/422/429/503 | nv-81 |
| GET | `/api/v1/personas/{id}/planes` con `?cursor=` → `PageResult[{id, nombre, personas, movilidad, costo_por_persona, veces_clonado, paradas[{lugar?, llega, minutos}]}]` solo `publico` | JWT, cuenta activa | 120 por hora (perfil) | 200/401/403/404/422/429/503 | nv-81 |
| GET | `/api/v1/personas/{id}/resenas` con `?cursor=` → `PageResult[{id, negocio{id, nombre, slug}, calificacion, aspectos, chips, comentario, fotos, util, respuesta_negocio?, creado_en}]` | JWT, cuenta activa | 120 por hora (perfil) | 200/401/403/404/422/429/503 | nv-81 |

Uso en la app: 26_PerfilAmigo pide cada pestaña la primera vez que se abre y «Ver más» sigue `siguiente_cursor` (que llega como `""` en la última página). Con los tres contadores en `null` no se pide ninguna lista y se muestra el candado; con solo `planes` o `resenas` en `null`, solo esa pestaña (D-77a). Las insignias destacadas abren una hoja con `GET .../insignias`, que se pide una vez (D-77b). Momentos abre 17_PostDetalle, Planes abre 29_PlanAmigo y Reseñas abre la ficha del lugar. Nada se guarda en Room.

## Contrato de votaciones: crear y «Falta tu voto» (nv-76)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-05). Si cambia allá, se actualiza aquí y en `specs/nv-76`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/grupos/{id}/votaciones` con `{parada_id, opciones[2 a 3 ids de negocios, sin repetir], cierra_en (RFC 3339, de 5 min a 7 días)}` → votación; una abierta por parada (409); parada fuera del plan u opción no disponible = 422 | JWT, organizador (integrante = 403) | global | 201/400/401/403/404/409/422 | nv-39 (J3) |
| GET | `/api/v1/votaciones/pendientes` → `{items[{id, grupo{id, nombre}, cierra_en}]}`; abiertas, sin vencer y sin mi voto, la que cierra antes primero; `nombre` es el del grupo o el del plan | JWT, cuenta activa | global | 200/401/403/503 | nv-84 (J3) |
| GET | `/api/v1/planes/{id}/paradas/{parada_id}/alternativas` → hasta 3 lugares cerca, del mismo giro y precio ±1 | JWT, dueño o integrante con `editar` | 60 por hora | 200/401/403/404/422/429/503 | nv-68 (A4) |

Uso en la app: «Proponer votación» sale en 48_Votar solo para el organizador. Las opciones son el lugar actual de la parada (siempre primero, así un empate deja la parada igual) más 1 o 2 de sus alternativas (D-76a). El cierre se elige con 4 chips y se manda en UTC sin fracciones de segundo con el reloj inyectado (D-76b). 409 = «ya hay una abierta en esa parada»; 403 = «solo quien organiza»; 422 muestra el mensaje del campo. «Falta tu voto» va arriba de 11_InicioAmigos, se lee con el feed y al volver a Inicio; si falla no tapa el feed. 48_Votar y 45_GrupoChat se releen al volver, así el plan fijado ya trae la parada ganadora (D-76c).

## Contrato de publicar el negocio (nv-99)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-03). Si cambia allá, se actualiza aquí y en `specs/nv-99`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| POST | `/api/v1/negocios/{id}/publicar` (antes `enviar-revision`, que se retira) → el negocio `aprobado` y visible al momento, sin revisión de un administrador, con `paso_alta: 6`; exige pasos 1–5, ≥ 3 fotos, INE y comprobante vigentes y consentimiento (422 con la lista de lo que falta); nombre o descripción con palabras bloqueadas = 422; ya publicado = 409 `alta_cerrada`; `verificado` sigue en `false` | JWT dueño | global | 200/401/403/404/409/422/503 | nv-55, nv-105 (A5) |

Uso en la app: «Publicar mi negocio» en 46_NegVerif, después de los pasos 4 y 6 y la CLABE si se escribió. Con 200 abre 47_NegListo publicado (D-99a). El consentimiento `datos_negocio` (`POST /usuarios/yo/consentimientos`) se registra al subir el primer documento, no al marcar la casilla (D-99b).

## Contrato del teléfono de la cuenta (nv-80)

Visto contra staging el 2026-12-06 (QA A y QA B). Si cambia en el backend, se actualiza aquí y en `specs/nv-80`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| PUT | `/api/v1/usuarios/yo/telefono` con `{telefono}` en E.164 (la API también quita espacios) → `{telefono_registrado: true}`; guarda solo el HMAC del número; el mismo número otra vez = 200; sin número = 422 «es obligatorio»; sin `+` o con largo inválido = 422 «debe estar en formato internacional»; el de otra cuenta = 409 | JWT, dueño | global | 200/401/409/422 | nv-05 (A1) |
| GET | `/api/v1/usuarios/yo` → solo se lee `telefono_registrado`; el número nunca vuelve | JWT, cuenta activa | global | 200/401 | nv-05 (A1) |

Uso en la app: 84_DatosPers muestra «Teléfono (opcional)» con «Ya registraste un teléfono» o vacío, y «Agregar teléfono» o «Cambiar teléfono» abre la hoja: lada (México +52 primero, EE. UU. y Canadá, España, Colombia, Argentina) y número. La app quita espacios, guiones, puntos y paréntesis y manda E.164; si el número ya trae `+`, la lada no se usa. El 409 y el 422 muestran el texto de la API. No se guarda en Room ni se registra (D-80a a D-80c).

## Contrato sin conexión (nv-81)

Visto contra staging el 2026-12-06 (QA B, solo lectura) y en `docs/endpoints.md` del backend. Si cambia en el backend, se actualiza aquí y en `specs/nv-81`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/planes/{id}/paquete-offline` → `{plan, lugares[ficha], reservas[{id, codigo, negocio_id, parada_id?, fecha_hora, personas, estado}], generado_en, version, sync_seq}`; solo planes de hoy o mañana en hora de México (si no, 422 `fuera_de_ventana`); ETag `"{version}-{sync_seq}"` y 304 con `If-None-Match` | JWT | 30 por hora | 200/304/401/403/404/422/429 | nv-47 (A6) |
| GET | `/api/v1/sync/cambios?desde=&limite=` → `{planes[], borrados[{tipo, id}], ajustes?, siguiente, hay_mas}`; sin `desde` es la descarga completa; `desde` = el `siguiente` anterior (opaco); de más de 30 días = 410 `requiere_completa`; inválido = 422 | JWT | global | 200/401/410/422 | nv-47 (A6) |
| POST | `/api/v1/sync/pendientes` con `{acciones[{id_cliente (8 a 64), tipo, plan_id?, parada_id?, version?, datos?}]}` (1 a 100) → `{resultados[{id_cliente, resultado, resultado_original?, plan_id?, plan?, ajustes?, error?}]}` en el mismo orden; `resultado` es `aplicada`, `duplicada`, `conflicto` (viaja la copia del servidor) o `rechazada` (con `error`) | JWT | 30 lotes por minuto | 200/400/401/403/422/429/503 | nv-47 (A6) |

Uso en la app: al abrir 39_Plan con red se guarda el paquete del plan de hoy o mañana en la base cifrada. Sin red, 39_Plan y 26_DetReserva lo leen con «Sin conexión. Datos guardados a las HH:mm.». Sin red solo se encolan «Cambiar nombre» (`plan.editar`) y «Quitar parada» (`parada.quitar`); `SyncWorker` (WorkManager, con red) los manda, una acción por plan en cada lote, y luego trae `sync/cambios` con el cursor guardado. Los conflictos y rechazos se ven en 39_Plan con «Entendido». El código de la reserva no se registra y todo se borra al cerrar sesión (D-81a a D-81e).

## Contrato de guardar, quitar y cupones cerca (nv-79)

Copiado de `docs/endpoints.md` de wherever-backend (`origin/main`, 2026-12-04). Si cambia allá, se actualiza aquí y en `specs/nv-79`.

| Método | Ruta, cuerpo y respuesta | Auth | Límite | Estados | Spec backend |
|---|---|---|---|---|---|
| GET | `/api/v1/cupones/cerca` con `?lat=&lng=&radio_km=&categoria=&cursor=&limite=` → `PageResult[cupón público con distancia_m]` del más cercano al más lejano; solo activos, vigentes y de negocios publicados; `radio_km` 0.1–20 (5 por omisión); no cuenta vistas | no | global | 200/422/429 | nv-61 (J6, P-14) |
| POST | `/api/v1/cupones/{id}/guardar` → 201 cupón de la cartera `{id, cupon_id, negocio_id, titulo, tipo, valor, negocio_nombre, estado, vence_en, creado_en}`; ya guardado = 409 con `mensaje: ya_guardado`; agotado = 409 con `mensaje: agotado` | JWT consumidor | 30/h por usuario | 201/401/403/404/409/429 | nv-61 (J6) |
| DELETE | `/api/v1/mis-cupones/{id}` → 204 sin cuerpo; quita el cupón de la cartera (no se restaura) | JWT consumidor | global | 204/401/403/404 | nv-61 (J6) |

Uso en la app: «Cerca de ti» en la pestaña Disponibles de 29_Cupones, a 5 km y solo con el permiso de ubicación ya dado (D-79c); «Guardar» en esa tarjeta (D-79a). «Quitar» espera 5 s con «Deshacer» antes del `DELETE` (D-79b).
