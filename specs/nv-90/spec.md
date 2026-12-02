# NV-90 — Avisos por canal y teléfono

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [121. Avisos por canal y teléfono](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-AvisosCanal). Rama `feat/nv-90-avisos-canal`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario elija cómo se entera (push y correo) y administre su teléfono desde 85_Ajustes.

## 2. Alcance / No-alcance

### Lo que se vio

La app no usa las preferencias de notificación ni quita el teléfono. Osmar validó 121.

### Historias y criterios de aceptación

- [ ] Push «Planes y amigos» (invitaciones, votos y mensajes) y «Recordatorios» (reservación y planes de hoy): `PATCH /usuarios/yo/preferencias` con `notificaciones{social, grupos, recordatorios_plan}`.
- [ ] Correo «Promociones» (cupones de negocios aliados): `PATCH /usuarios/yo/privacidad` con `promociones_correo`.
- [ ] Teléfono: muestra el número enmascarado y «Quitar mi teléfono» con el aviso del diseño.
- [ ] Los avisos de reservas no se pueden apagar (la API responde 422 a `reservas: false`); la app no muestra ese interruptor.

### No-alcance

- Horario de silencio.
- Lista de dispositivos.

### Estados

Guardando, error y sin red.

### Depende de

nv-80 (teléfono) y las brechas con el backend.

## 3. Contratos (API y navegación)

- `PATCH /api/v1/usuarios/yo/preferencias`.
- `PATCH /api/v1/usuarios/yo/privacidad`.
- `PUT /api/v1/usuarios/yo/telefono` (nv-80).

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Brechas entre el diseño y la API

- **«Resumen semanal» por correo**: la API no lo tiene. Se deja fuera o se pide al backend.
- **Quitar el teléfono**: la API solo tiene `PUT /usuarios/yo/telefono`. Se pide `DELETE` al backend; mientras, «Quitar» apaga `buscable_por_telefono` en privacidad.
- **Número enmascarado**: la API guarda solo el HMAC del teléfono y no puede devolverlo. La app muestra «Teléfono registrado» o se pide guardar los últimos 2 dígitos.
- **Por teléfono (dispositivo)**: `PUT /dispositivos/{id}` con `canales_activos` permite avisos distintos por teléfono; 121 los trata como de la cuenta. Se usan las preferencias de la cuenta.

## 4. Modelo de datos

Se reutilizan los DTO de preferencias y privacidad. Sin Room.

## 5. Seguridad y privacidad

El número no se muestra completo ni se registra; el token de FCM tampoco.

## 6. Tests / Gates

- Unit: ViewModel de 121 (cada interruptor y quitar teléfono).
- Data: `UsersRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`; el número no aparece en logs.
- Teléfono: apagar «Planes y amigos» y comprobar que no llega el push.

## 7. Plan de entrega

Un PR: "feat(nv-90): avisos por canal y teléfono". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
