# NV-80 — Datos personales: cambiar el teléfono

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 84_DatosPers (teléfono). Rama `feat/nv-80-telefono`. **Implementada y probada en el teléfono el 2026-12-06 (Diego, `docs/pruebas-telefono.md` #75).**

## 1. Objetivo

Que el usuario agregue o cambie su teléfono desde 84_DatosPers.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene `PUT /usuarios/yo/telefono` (formato E.164, se guarda solo su HMAC) y la app no lo usa.

### Historias y criterios de aceptación

- [x] 84_DatosPers abre una hoja con lada de país y número; la app quita espacios y guiones antes de mandar (D-80b).
- [x] Número repetido (409) y formato inválido (422) muestran su texto.
- [x] La fila dice si ya hay un teléfono; el número no se muestra porque la API no lo devuelve (D-80a).

### Decisiones tomadas

- **D-80a — qué muestra la fila.** La API guarda solo el HMAC y nunca devuelve el número: «Teléfono (opcional)» muestra «Ya registraste un teléfono» o queda vacío, con «Cambiar teléfono» o «Agregar teléfono». `telefono_registrado` se lee de `GET /usuarios/yo` al abrir la pantalla, sin guardarlo en Room (sin migración); sin red no se sabe y el enlace dice «Agregar teléfono». La hoja siempre abre vacía. No hay forma de borrar el número (solo `PUT`): «Quitar» sigue siendo apagar «buscable por teléfono» en 121_Avisos.
- **D-80b — lada y normalización.** Chips con México +52 (elegido de inicio), EE. UU. y Canadá +1, España +34, Colombia +57 y Argentina +54. La app quita espacios, guiones, puntos y paréntesis, antepone la lada y revisa E.164 (`+`, sin cero inicial, 8 a 15 dígitos) antes de llamar; si lo escrito ya empieza con `+`, la lada no se usa. Inválido en la app: «Revisa el número…» sin llamar a la API.
- **D-80c — ViewModel aparte.** `PhoneViewModel` vive junto a `EditProfileViewModel` (como el de la foto) para no mezclar la hoja con el guardado del nombre y la ciudad; usa `AccountRepository` (`changePhone`, `phoneRegistered`). El 409 muestra el texto de la API («El teléfono ya está registrado en otra cuenta») o el propio si no trae; el 422, el mensaje del campo `telefono`.

### No-alcance

- Verificar el teléfono con SMS.
- Buscar amigos por agenda (07_EncuentraAmigos).

### Estados

Editando, guardando, repetido, inválido y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `PUT /api/v1/usuarios/yo/telefono` con `{telefono}` → `{telefono_registrado}`; 409 repetido y 422 formato (ver `docs/routes.md`, contrato nv-80).
- `GET /api/v1/usuarios/yo`: solo `telefono_registrado`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Sin Room; el número no se guarda en el teléfono.

## 5. Seguridad y privacidad

El número es dato personal: no se registra en logs ni en analítica.

## 6. Tests / Gates

- Unit: `feature/account/domain/PhoneNumberTest` (normalización a E.164) y `feature/profile/ui/PhoneViewModelTest`.
- Data: `integration/AccountIntegrationTest` con MockWebServer (PUT con su cuerpo, 409, 422 con campo, `telefono_registrado`); comprueba que el número no aparece en los logs de la cadena real.
- Security: `ArchitectureTest`, `SourceSecurityTest` y `security/PhoneSecurityTest` (sin Room, disco ni logs; la respuesta no trae el número).
- Capturas: `84_datos_personales` (fila con teléfono) y `84_telefono` (hoja con el aviso de repetido), en claro, oscuro y chica con letra grande.
- Contrato visto contra staging el 2026-12-06: sin número 422, sin `+` 422, largo inválido 422, con espacios 200 (la API los quita), mismo número 200, número de otra cuenta 409. QA A quedó con el número ficticio de la maqueta.
- Teléfono (2026-12-06, Samsung SM-A346M): QA A ve la fila, el aviso de número corto, guarda con paréntesis y guiones y cambia la lada; el 409 en pantalla no se probó (`docs/pruebas-telefono.md` #75).

## 7. Plan de entrega

Un PR: "feat(nv-80): datos personales: cambiar el teléfono". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Diego, 2026-12-06): implementada, compuertas locales, contrato contra staging y probada en el teléfono; falta la firma de Osmar.
