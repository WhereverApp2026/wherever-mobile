# NV-90 — Avisos por canal y teléfono

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [121. Avisos por canal y teléfono](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-AvisosCanal). Rama `feat/nv-90-avisos-canal`. **Implementada (2026-12-02); falta el teléfono.**

## 1. Objetivo

Que el usuario elija cómo se entera (push y correo) y administre su teléfono desde 85_Ajustes.

## 2. Alcance / No-alcance

### Lo que se vio

La app no usa las preferencias de notificación ni quita el teléfono. Osmar validó 121.

### Historias y criterios de aceptación

- [x] Push «Planes y amigos» (invitaciones, votos y mensajes) y «Recordatorios» (reservación y planes de hoy): `PATCH /usuarios/yo/preferencias` con `notificaciones{social, grupos, recordatorios_plan}`.
- [x] Correo «Promociones» (cupones de negocios aliados): `PATCH /usuarios/yo/privacidad` con `promociones_correo`.
- [x] Teléfono: muestra «Teléfono registrado» y «Quitar mi teléfono», que apaga `buscable_por_telefono` (`PATCH /usuarios/yo/privacidad`) con el aviso del diseño.
- [x] Los avisos de reservas no se pueden apagar (la API responde 422 a `reservas: false`); la app no muestra ese interruptor.

### No-alcance

- Horario de silencio.
- Lista de dispositivos.

### Estados

Guardando, error y sin red.

### Depende de

nv-80 (teléfono).

## 3. Contratos (API y navegación)

- `PATCH /api/v1/usuarios/yo/preferencias`.
- `PATCH /api/v1/usuarios/yo/privacidad`.
- `PUT /api/v1/usuarios/yo/telefono` (nv-80).

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Diferencias con el diseño (decisión de Osmar, 2026-12-02: lo que la API no tiene queda fuera)

- **Fuera:** «Resumen semanal» por correo. La API no lo tiene.
- **Se adapta:** la API no borra el teléfono (solo `PUT`); «Quitar mi teléfono» apaga `buscable_por_telefono`, que es lo que promete el aviso del diseño.
- **Se adapta:** la API guarda solo el HMAC del teléfono y no puede devolverlo; en lugar de «+52 77 •••• ••12» se lee «Teléfono registrado».
- **Se adapta:** 121 trata los avisos como de la cuenta; se usan las preferencias de la cuenta, no `canales_activos` por dispositivo.

### Decisiones al implementar (2026-12-02)

- La API no dice si hay un teléfono guardado: «Teléfono registrado» solo se muestra con `buscable_por_telefono` encendido.
- nv-80 (cambiar el teléfono) no está en `main`; 121 no enlaza a esa pantalla.

## 4. Modelo de datos

Se reutilizan los DTO de preferencias y privacidad. Sin Room.

## 5. Seguridad y privacidad

El número no se muestra completo ni se registra; el token de FCM tampoco.

## 6. Tests / Gates

- Unit: ViewModel de 121 (cada interruptor y quitar teléfono).
- Data: `UsersRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`; el número no aparece en logs.
- Teléfono: apagar «Planes y amigos» y comprobar que no llega el push.

Archivos reales:

- Unit: `NotificationChannelsViewModelTest`.
- Data: `ProfileIntegrationTest`.
- Capturas en `ScreenshotTest`.
- Teléfono: **pendiente** (`docs/pruebas-telefono.md` #58).

## 7. Plan de entrega

Un PR: "feat(nv-90): avisos por canal y teléfono". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-02): implementada; pruebas JVM, ktlint y detekt verdes en local; lo demás, en la CI del PR. Faltan la prueba en teléfono, cotejar con el canvas y la revisión de Osmar.
