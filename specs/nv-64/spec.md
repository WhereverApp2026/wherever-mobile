# NV-64 — QR del mostrador del negocio

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-30: para probar reseñas (51 y 52) el viajero necesita un check-in, y lejos del negocio solo se puede con el QR del mostrador, que la app del negocio no mostraba. Rama `feat/nv-64-qr-mostrador`. Toca `nv-38` (58_NegPerfil) y `nv-30` (llegada del viajero).

## 1. Objetivo

Que el negocio vea e imprima su QR del mostrador, y que el viajero, al escanearlo con «Ya llegué», registre su visita y pueda reseñar.

## 2. Alcance / No-alcance

### Lo que se vio

- «Por reseñar» sale de los check-ins válidos del viajero (`GET /resenas/pendientes`), no de las reservas: el «Llegó» que marca el negocio con el código de la reserva no habilita reseña.
- El check-in se hace por ubicación (≤ 100 m del negocio) o con el QR del mostrador (`metodo: qr_negocio`). El backend da ese QR (`GET /negocios/{id}/qr` → `{contenido: "wherever://checkin/{qr_checkin}"}`, nv-56), pero ninguna pantalla del negocio lo pedía.
- Del lado del viajero, la pantalla de llegada validaba el texto completo del QR (`wherever://checkin/…`) con `isValidCheckinCode`, que rechaza «:» y «/»: un QR real daba «código no válido».

### Historias y criterios de aceptación

- [x] 58_NegPerfil tiene la fila «QR del mostrador», que abre una pantalla con el QR (`GET /negocios/{id}/qr`), una explicación de para qué sirve y el aviso de imprimirlo; con error, reintentar.
- [x] El QR se dibuja con `QrCode` de 25_MiCodigo (oscuro sobre blanco también en tema oscuro).
- [x] La llegada del viajero toma el código de `wherever://checkin/{código}` antes de validarlo y lo manda como `codigo` a `POST /checkins`; un código suelto se manda igual que antes.
- [x] La pantalla del QR marca la pestaña «Negocio» en la barra inferior.

### Decisiones

- **D-64a — pantalla sin maqueta.** No hay frame en Figma; se arma con los componentes de 25_MiCodigo y del perfil del negocio. **Para revisar con Jorge.** Va dentro de la navegación del modo negocio (`BusinessCounterQrDestination`), sin tocar `navigation/`.

### No-alcance

- Compartir o descargar el QR como imagen o PDF para imprimir: se puede proponer aparte.
- Regenerar el código: la API no lo ofrece.

### Estados

Cargando, error con reintentar y listo.

## 3. Contratos (API y navegación)

- `GET /api/v1/negocios/{id}/qr` → `{contenido}` (JWT dueño; backend nv-56).
- `POST /api/v1/checkins` con `metodo: qr_negocio` y `codigo` (nv-30, sin cambios).
- Navegación interna del modo negocio: `BusinessCounterQrDestination`. Sin rutas nuevas en `navigation/Routes.kt`.

## 4. Modelo de datos

`CounterQrDto` (datos), `BusinessProfileRepository.counterQr` y `checkinCodeFromQr` (dominio). Sin Room.

## 5. Seguridad y privacidad

El código del mostrador no es secreto (se imprime), pero no se guarda en el teléfono ni va a los logs (solo método, ruta y código HTTP). Solo HTTPS.

## 6. Tests / Gates

- Unit: `CounterQrViewModelTest` (QR, error y reintento; `checkinCodeFromQr`); `ArrivalViewModelTest`: el QR real manda solo su código.
- Data: `BusinessProfileRepositoryImplTest`: `GET /negocios/n1/qr` devuelve el contenido.
- Security y Arquitectura: sin cambios; `SourceSecurityTest` y `ArchitectureTest` verdes.
- UI: captura de Roborazzi `neg_qr_mostrador` (claro, oscuro, chica con letra grande).
- Prueba en teléfono: el negocio muestra su QR; el viajero lo escanea desde un plan con «Ya llegué» y la visita aparece en «Por reseñar».

## 7. Plan de entrega

Un PR: "feat(nv-64): QR del mostrador del negocio y check-in con ese QR". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-30): en el Samsung, «QR del mostrador» → `GET /negocios/{id}/qr` 200; Borre lo escaneó con «Ya llegué», el café apareció en «Por reseñar», publicó la reseña y Prueba QA la respondió con IA (51 y 52). Pendiente de Osmar; D-64a para revisar con Jorge.
