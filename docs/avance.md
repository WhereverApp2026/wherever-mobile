# Avance de Wherever Móvil: pantallas que funcionan

> **Métrica (desde 2026-11-19):** pantallas que funcionan de verdad / 162 frames de la maqueta (`specs/README.md`).
> Una pantalla cuenta si tiene código, llama a la API real, maneja carga, error y vacío, tiene pruebas y se probó en el teléfono.
> "Con datos locales" = UI completa con repositorio falso detrás de una interfaz porque falta el endpoint (`docs/revision-jorge.md`); se cuentan aparte y **no** suman al % real.

## Corte actual (2026-12-02, 162/162: 15_Llegar y 18_Navegando)

«Hechas» = funcionan con la API real y se probaron en el teléfono contra staging. «En ramas sin integrar» = 0: las 22 de Negocios probadas el 2026-11-30 entraron a `main` con #88 y la integración #107 (#99, #101, #102, #103, #104, #84, #106 y #105); las demás ramas con avance están en `main` (salvo AGP 9.5.2 y coil 3.6.3, que no compilan con SDK 36).

| Área | Specs (frames) | Hechas | En ramas sin integrar | Faltantes | Total | % |
|---|---|---|---|---|---|---|
| Auth/Onboarding | nv-06 a nv-11 | 9 | 0 | 0 | 9 | 100 % |
| Inicio/Feed | nv-17 | 15 | 0 | 0 | 15 | 100 % |
| Explorar/Mapa | nv-19, nv-21 (30, 31, 32), nv-22 | 9 | 0 | 0 | 9 | 100 % |
| Detalle de lugar | nv-21 (33_Detalle y variantes), nv-27, nv-32 | 22 | 0 | 0 | 22 | 100 % |
| Social | nv-20, nv-25, nv-31 | 40 | 0 | 0 | 40 | 100 % |
| Planes/IA | nv-23, nv-24, nv-26, nv-28, nv-30 | 22 | 0 | 0 | 22 | 100 % |
| Perfil/Ajustes | nv-13, nv-14, nv-15, nv-33 | 8 | 0 | 0 | 8 | 100 % |
| Notificaciones | nv-18 | 4 | 0 | 0 | 4 | 100 % |
| Negocios/Sello | nv-34 a nv-38, 34_Sello | 27 | 0 | 0 | 27 | 100 % |
| Otros | nv-16, nv-29 | 6 | 0 | 0 | 6 | 100 % |
| **Total** | | **162** | **0** | **0** | **162** | **100 %** |

Auth/Onboarding (nv-70, 2026-12-02): «Continuar con Google» de 03_Login y 05_Registro deja de decir «llega pronto» y entra con Google contra staging (`docs/pruebas-telefono.md` #50). No suma frames: las dos pantallas ya contaban.

Inicio/Feed (PR #115, 2026-12-02): 29_PlanAmigo, `PlanAmigo · *`, 14_MeApunto, 15_Crear y `Historia · *` probados en el Xiaomi contra staging con QA D y QA B (`docs/pruebas-telefono.md` #44). Inicio/Feed 15/15.

Cambio respecto al corte anterior (104): 25_MiCodigo (escanear), 42_Compartir, `ChatAmigo · *`, `GrupoChat · Familia Reséndiz`, `GrupoChat · Nosotros` y 47_PuntoMedio, probados contra staging el 2026-11-29 en el Samsung SM-A346M con QA A, QA B y QA C (`docs/pruebas-telefono.md` #1 y #31). En Social solo faltan `07_EncuentraAmigos` y su variante: buscar en contactos manda a staging los números reales de la agenda (#17).

Planes/IA (110 → 114): 13_Mapa, 14_MapaFull, `Plan · *` (Paseo familiar) y `Vaca · todos pagaron` probados el 2026-11-29 (#32). Generando 4/4 probado el 2026-12-01 en el emulador con el GPS en Tula (#40). 26_CheckinOk probado el 2026-12-01 en el teléfono con el código del mostrador (#40); por ubicación no puede pasar con el permiso aproximado (Android da ~2 km y la API pide ≤ 100 m, D-30g). 15_Llegar y 18_Navegando el 2026-12-02 con `GET /geo/ruta` (backend PR #171), probadas en el emulador contra staging con el GPS en Tula y en el Xiaomi 2207117BPG con QA B (#51): Planes/IA 22/22.

Detalle de lugar (156 → 160, 2026-12-02): 35_Pasarela, 36_PagoError y `DetReserva · *` («Apartada» con «Pagar anticipo» y «Confirmada · Anticipo pagado») probados en el teléfono con Stripe en modo de prueba (`docs/pruebas-telefono.md` #46): pago con éxito, rechazo, hoja cerrada y apartado vencido (410).

Detalle de lugar (151 → 152, 2026-12-02): 38_CambiarHora pasa a hoja con día, hora disponible, política y «Confirmar cambio» (`docs/pruebas-telefono.md` #45). Faltan 35_Pasarela y 36_PagoError (PR #114 de Osmar, con Stripe) y `DetReserva · *` (necesitan pagar el anticipo).

Detalle de lugar (114 → 116): `Detalle · *` con reserva (ficha con Sello → Reservar → 22_Reserva) y 27_Cancelar, probados el 2026-11-29 (#33). No cuentan aún: 38_CambiarHora (cambia la hora contra staging, pero es un diálogo solo con horas: faltan día, política y «Confirmar cambio» del frame), `DetReserva · *` (staging no tiene reservas confirmadas por el negocio ni con anticipo pendiente) y 35_Pasarela/36_PagoError (sin Stripe).

Negocios/Sello (0 → 22 en ramas sin integrar, 2026-11-30): probadas en el Samsung SM-A315G contra staging con Prueba QA y Borre (`docs/pruebas-telefono.md` #38 a #42): el alta 42 a 47; 48, 49, 50 y 56 (nv-35); 51, 52 y NegMomentos (nv-36); 53, 54 y 55 (nv-37); 57, 58, 87, 88, 89 y 90 (nv-38). Se probaron con una build que junta los arreglos que salieron en la misma prueba, y **la app de `main` no las puede abrir** (un negocio aprobado no entra al Panel): cuentan al fusionar #88 (nv-59), #99 (nv-60), #101 (nv-61), #102 (nv-62), #103 (nv-63) y #104 (nv-64). Faltan las 4 variantes `NegCheckin · *` con anticipo (staging sin cobros activos). 34_Sello (119 → 120) sí cuenta ya: se abre desde la ficha de Restaurante Cafe Madero con la app de `main` (#43).

## Registro de cortes

| Fecha | Commit | Área cerrada | Funcionan | % real |
|---|---|---|---|---|
| 2026-11-19 | `30305af` | Punto de partida (nv-54 integrado) | 52 | 32,1 % |
| 2026-11-19 | `c528045` | Perfil: Insignias (datos locales) | 52 (+1 locales) | 32,1 % |
| 2026-11-19 | después de `c528045` | Recuperar contraseña: Nueva contraseña y enlaces del correo | 53 (+1 locales) | 32,7 % |
| 2026-11-19 | después de `7f8866f` | Notificaciones: aviso en la app, bloqueo y Aceptar | 54 (+1 locales) | 33,3 % |
| 2026-11-19 | después de `76718f1` | Búsqueda unificada integrada (las 3 ya contadas pasan a tener su pantalla propia) | 54 (+1 locales) | 33,3 % |
| 2026-11-20 | nv-16 integrado | 89_SinConexion, mantenimiento y versión mínima | 55 (+1 locales) | 34,0 % |
| 2026-11-20 | `099142e` + prueba | 08_Permisos probado en teléfono | 56 (+1 locales) | 34,6 % |
| 2026-11-20 | nv-19 Personas | BuscarPersonas · solicitud enviada (y Amigos) | 57 (+1 locales) | 35,2 % |
| 2026-11-20 | nv-17 feed de amigos | 11_InicioAmigos, 12_InicioMas, InicioMas · solicitud enviada, 17_PostDetalle | 61 (+1 locales) | 37,7 % |
| 2026-11-20 | nv-20 opciones de amigo | 27_AmigoOpc: Silenciar, Eliminar, Bloquear | 62 (+1 locales) | 38,3 % |
| 2026-11-23 | #68 mapa | 32_ExpMapa con osmdroid contra staging | 96 | 59,3 % |
| 2026-11-24 | #68 social nv-17 | 13_Reacciones y 16_Historia contra staging (QA A/B); arreglos de conteo y «Ver más» en comentarios | 98 | 60,5 % |
| 2026-11-24 | #68 social y vaca | InvitarPlan y 45_AgregarGasto contra staging (QA A/B); 26_PerfilAmigo con `nivel` como objeto | 100 | 61,7 % |
| 2026-11-24 | #74 punto medio | 47_PuntoMedio | 100 | 61,7 % |
| 2026-11-25 | integración en `main` | ChatAmigo probado contra staging; ramas de Dependabot, devsecops, chat y docs integradas (sin pantallas nuevas) | 101 | 62,3 % |
| 2026-11-27 | #75 cupones | 29_Cupones, 47_DetCupon y DetCupon · 15 % contra staging (QA B); #79 arreglos del negocio sin pantallas nuevas | 104 | 64,2 % |
| 2026-11-29 | Social en teléfono | 25_MiCodigo, 42_Compartir, `ChatAmigo · *`, las dos variantes de GrupoChat y 47_PuntoMedio contra staging (QA A/B/C) | 110 | 67,9 % |
| 2026-11-29 | Planes en teléfono | 13_Mapa, 14_MapaFull, `Plan · *` y `Vaca · todos pagaron` contra staging (QA A/B) | 114 | 70,4 % |
| 2026-11-29 | Detalle en teléfono | `Detalle · *` con reserva y 27_Cancelar contra staging (QA A) | 116 | 71,6 % |
| 2026-11-30 | 13_Reacciones con Agregar/Pendiente | `Reacciones · solicitud enviada` contra staging (QA A ve «Pendiente» en QA C) | 117 | 72,2 % |
| 2026-11-30 | Cupones de monto y regalo | `DetCupon · $50 en tu consumo` y `DetCupon · Postre de cortesía` contra staging (QA B) | 119 | 73,5 % |
| 2026-11-30 | Negocios en teléfono (ramas sin integrar) | Alta 42–47, 48–58 y 87–90 y NegMomentos contra staging (Prueba QA y Borre); cuentan al fusionar #88, #99, #101, #102, #103 y #104 | 119 (+22 en ramas) | 73,5 % (87,0 % al integrar) |
| 2026-11-30 | 34_Sello | Desde la ficha de Restaurante Cafe Madero (Borre): qué es, los cuatro requisitos y «Negocios con Sello cerca» vacío fuera de Tula | 120 (+22 en ramas) | 74,1 % (87,7 % al integrar) |
| 2026-11-30 | #88 y #107 integrados | Las 22 de Negocios pasan a `main` (nv-59 a nv-64); entran también nv-58 (códigos de 6 dígitos, sin probar en teléfono) y nv-65 (mi ubicación en Explorar) | 142 | 87,7 % |
| 2026-12-01 | Social completo | 07_EncuentraAmigos y `EncuentraAmigos · solicitud enviada` en el emulador con una agenda de prueba (QA A encuentra a QA C) | 144 | 88,9 % |
| 2026-12-01 | Generando 4/4 | Plan con IA generado en el emulador con el GPS en Tula; el check-in manda `precision_m` (D-30c) | 145 | 89,5 % |
| 2026-12-01 | 26_CheckinOk | Check-in con el código del mostrador en el teléfono (QA B en Cafe Prueba QA) | 146 | 90,1 % |
| 2026-12-01 | `NegCheckin · Familia Ortega` (nv-66) | Anticipo de $30 por persona en 55_NegHoras; reserva de Borre para 2 con anticipo de $60; check-in «Pago pendiente · Anticipo por cobrar $60». Las otras 3 variantes («Pagado») se prueban con el pago de nv-68 | 153 | 94,4 % |
| 2026-12-02 | Negocios completo (nv-67) | Borre paga el anticipo de $60 con Stripe (nv-68) y el dueño ve `NegCheckin · *` «Pagado · Anticipo cobrado» y confirma la llegada; las otras 3 variantes quedan probadas. Check-in sin pagar avisa en vez del 409 y 55 muestra las horas locales | 156 | 96,3 % |
| 2026-12-02 | Detalle de lugar completo | 35_Pasarela, 36_PagoError y `DetReserva · *` con Stripe en modo de prueba (éxito, rechazo, hoja cerrada y apartado vencido) | 160 | 98,8 % |
| 2026-12-02 | 15_Llegar y 18_Navegando | Ruta con `GET /geo/ruta` en el emulador (QA A) y en el Xiaomi (QA B) contra staging (Tarde de tacos QA): pestañas, estimada punteada, precisa al iniciar, llegada y check-in por ubicación | 162 | 100 % |

---

# Histórico: avance por story points (hasta 2026-11-18)


> Fuente: `Wherever_Product_Backlog_v3.xlsx` (hoja Historias): 238 historias y 684 story points (SP). Meta del 50 %: más de 342 SP.
> Se actualiza al abrir cada PR. Los PR los fusiona Jorge; un PR abierto cuenta aparte ("En PR").

## Cómo se cuenta

- **Hecha:** la historia se puede usar de punta a punta. Si tiene pantalla, está en la app y llama a la API real. Si es solo de servidor ("Sin pantalla"), está construida en `wherever-backend` (`origin/main`, nv-01 a nv-75).
- **En PR:** el código está en un PR abierto con las compuertas locales en verde, sin merge.
- **Parcial:** falta algún criterio de aceptación. No suma puntos.
- No se cuentan las historias del panel web de administración, porque no son de esta app y no hay panel. Tampoco las que no tienen construido su lado móvil, aunque su API ya exista.

## Corte del 2026-11-18, al empezar (main = `63746f9`)

| | Historias | SP | % de 684 |
|---|---|---|---|
| Hechas | 31 | 100 | **14,6 %** |
| En PR (#22, push) | 1 | 3 | 0,4 % |
| Must hechas | — | 78 de 336 | 23,2 % |

### Qué está hecho
- Cuenta y acceso (Sprint 1): Bienvenida, Registro, Login con sesión recordada, Recuperar contraseña, Gustos con presupuesto y alergias con consentimiento, Perfil, Editar perfil, Ajustes, Sesiones, Privacidad, Eliminar cuenta y Eliminación pendiente.
- Base técnica: tokens cifrados con Keystore, refresh único, Room, CI con 23 pasos, APK firmada en Play Store y transiciones (nv-45).
- Servidor: la API cubre casi todo el backlog (lugares, recomendaciones, IA, planes, grupos, reservas, pagos, cupones, reseñas, amigos, notificaciones y negocio).

### Qué está en PR
- #22 `feat/notificaciones-push` (nv-46): push con Firebase. CI en verde; falta la prueba en el teléfono y el merge.
- PR de Dependabot #5 a #12 y #23, sin revisar.

### Qué falta
- Lado móvil de Inicio, Explorar, ficha del negocio, plan con IA, itinerario, reservas y pagos, cupones, check-in y reseñas, grupos, amigos, notificaciones, lealtad y modo negocio.
- Arranque: tarjetas de bienvenida, términos, permiso de ubicación y de avisos, y aviso de versión mínima.
- Staging no tiene negocios cargados (`/categorias` da 0 en los 6 giros). Las pantallas de catálogo mostrarán su estado vacío hasta que un administrador cargue `docs/semilla-negocios.csv` del backend.

### Por épica (al empezar)

| Épica | SP | Hechos | En PR | % |
|---|---|---|---|---|
| EP-01 Arranque, permisos y privacidad | 25 | 0 | 0 | 0 % |
| EP-02 Cuenta, acceso y cambio de modo | 24 | 10 | 0 | 42 % |
| EP-03 Onboarding de gustos | 9 | 7 | 0 | 78 % |
| EP-04 Inicio y exploración | 31 | 0 | 0 | 0 % |
| EP-05 Asistente de IA y recomendación contextual | 68 | 5 | 0 | 7 % |
| EP-06 Itinerario editable | 53 | 0 | 0 | 0 % |
| EP-07 Ficha de negocio, calificaciones y afluencia | 29 | 5 | 0 | 17 % |
| EP-08 Reservas y pagos | 62 | 3 | 0 | 5 % |
| EP-09 Cupones | 29 | 0 | 0 | 0 % |
| EP-10 Planes grupales y Vaca virtual | 53 | 0 | 0 | 0 % |
| EP-11 Check-in y reseñas verificadas | 35 | 10 | 0 | 29 % |
| EP-12 Lealtad, pasaporte y recuerdos | 22 | 0 | 0 | 0 % |
| EP-13 Alta y verificación de negocios | 27 | 0 | 0 | 0 % |
| EP-14 Panel y estadísticas del negocio | 18 | 0 | 0 | 0 % |
| EP-15 Notificaciones | 21 | 0 | 0 | 0 % |
| EP-16 Administración de la plataforma | 39 | 0 | 0 | 0 % |
| EP-17 Habilitadores técnicos | 81 | 56 | 3 | 69 % |
| EP-18 Primer y segundo plano | 37 | 2 | 0 | 5 % |
| EP-19 Amigos y círculo social | 21 | 2 | 0 | 10 % |

### Historias hechas o parciales al empezar

| Historia | SP | Estado | Dónde |
|---|---|---|---|
| US-012 Registro | 3 | Hecha | nv-09, nv-42 |
| US-013 Login y sesión recordada | 3 | Hecha | nv-07, nv-12 |
| US-019 Cerrar sesión | 1 | Hecha | nv-13 |
| US-020, US-021, US-022, US-024 Gustos | 7 | Hecha | nv-10, nv-43, nv-44 |
| US-158 Tokens y refresh | 5 | Hecha | nv-12 |
| US-181 Sesión que se renueva sola | 2 | Hecha | nv-12 |
| US-185 Eliminar cuenta | 3 | Hecha | nv-15 |
| US-226 Datos sensibles cifrados | 5 | Hecha | Keystore; backend nv-48/49 |
| US-236 Buscable por teléfono | 2 | Hecha | nv-15 |
| US-156, US-164, US-225 Arquitectura, pruebas y APK firmada | 13 | Hecha | nv-04, nv-39, nv-41 |
| US-157, 159, 160, 161, 166 Datos, IA, clima, pagos y motor | 25 | Hecha (servidor) | backend nv-01 a nv-60 |
| US-115, 119, 189, 190, 197, 200, 211, 212, 228, 229, 231 | 31 | Hecha (servidor) | backend nv-15 a nv-66 |
| US-162 Push con Firebase | 3 | En PR #22 | nv-46 |
| US-001 Splash | 2 | Parcial: falta versión mínima y Sin conexión | nv-06 |
| US-007 Mis datos | 5 | Parcial: falta Descargar y Borrar historial | nv-15 |
| US-010 Consentimiento aparte | 2 | Parcial: falta el de ánimo | nv-43 |
| US-014 Recuperar contraseña | 2 | Parcial: falta Nueva contraseña desde el enlace | nv-08 |
| US-017 Editar perfil | 2 | Parcial: falta foto, correo, contraseña y tamaño de texto | nv-14 |
| US-148 Elegir avisos | 3 | Parcial: falta horario silencioso | nv-13 |

## Pendientes (lista viva, 2026-11-18 17:30)

Se cierran en este orden. ✅ = cerrado, con el PR o el motivo.

| # | Pendiente | Dónde | Estado |
|---|---|---|---|
| P1 | Rama `fix/auth-telefono` (nv-49) sin PR | autenticación en el teléfono | en curso |
| P2 | Fotos: perfil, reseñas y postales | nv-50 | en curso |
| P3 | `/inicio` da 422 sin `lat`/`lng`: Inicio vacío sin permiso de ubicación | PR #24 (nv-47) | abierto |
| P4 | Rama `feat/plan-ia` (nv-48) con un commit WIP, sin compuertas ni PR | plan con IA | abierto |
| P5 | PR #22 (push): CI verde, falta probar el registro del token en el teléfono | nv-46 | abierto |
| P6 | Correo de recuperación y verificación no sale (staging sin SMTP) | equipo de API | anotado |
| P7 | Staging sin negocios ni ciudades (`/categorias` en 0, `ciudades` vacío) | equipo de API | anotado |
| P8 | APK de release sin probar en el teléfono (aviso de R8, nv-41) | release | abierto |
| P9 | Pantallas sin conectar: Descargar datos y Borrar historial (US-007), Nueva contraseña desde el enlace (US-014), cambiar correo y contraseña (US-017), horario silencioso (US-148) | cuenta | abierto |
| P10 | Pantallas sin construir con API lista: notificaciones, amigos, reservas y pagos, cupones, check-in y reseñas, grupos y Vaca, recuerdos, modo negocio | backlog | abierto |
| P11 | Bienvenida en horizontal: los íconos decorativos tapan el texto | nv-06 | abierto |
| P12 | Tareas sin marcar en specs: pruebas de UI en CI y "en el teléfono" de nv-42 a nv-47 | specs | abierto |
| P13 | 9 PR de Dependabot (#5 a #12 y #23) sin revisar; varios son saltos mayores que exigen `compileSdk 37` | dependencias | abierto |
| P14 | `main` sin protección de rama (constitución §8): requiere administrador | GitHub | fuera de alcance (permisos) |
| P15 | Proveedor de mapas (D25) y numeración única de pantallas (D23) | decisiones | abierto |
| P16 | Sin TODO ni FIXME en `app/src` (revisado con grep) | código | ✅ |

## Plan para pasar del 50 %

Orden: Must con pantalla y API lista, en el orden en que las usa una persona.

| PR | Spec | Historias | SP |
|---|---|---|---|
| Inicio, Explorar y ficha del lugar | nv-47 | 22 historias de EP-01, EP-04, EP-05 y EP-07 | 57 |
| Plan con IA e itinerario editable | nv-48 | EP-05 y EP-06 | ~60 |
| Reservas, pagos y cupones | nv-49 | EP-08 y EP-09 | ~45 |
| Check-in, reseñas, notificaciones y amigos | nv-50+ | EP-11, EP-15 y EP-19 | ~45 |

(La tabla crece con cada PR; el registro de cada uno está abajo.)

## Registro de PR

| PR | Spec | Historias | SP | % acumulado (con PR abiertos) |
|---|---|---|---|---|
| Inicio, Explorar y ficha del lugar | nv-47 | US-004, 009, 025, 027, 030, 032, 034, 037, 047, 053, 062, 067, 068, 069, 070, 071, 072, 073, 074, 111, 121, 187 (parciales: US-028, US-029) | 57 | 23,4 % (160 SP) |
| Integración en `main` (push, auth, plan con IA, foto) | nv-46, nv-48, nv-49, nv-50 | US-162; US-010, 033, 035, 039 a 046, 048 a 050, 055 a 058, 061, 063, 064, 066 (parciales: US-017, US-065) | 69 | 33,5 % (229 SP) |
| Cuenta: contraseña, correo y mis datos | nv-51 | US-007 | 5 | 34,2 % (234 SP) |
| Avisos y horario silencioso | nv-52 | US-147, US-148 | 5 | 34,9 % (239 SP) |
| Amigos | nv-53 | US-232, US-233, US-235, US-238 (parcial: US-234 sin QR) | 13 | 36,8 % (252 SP) |
