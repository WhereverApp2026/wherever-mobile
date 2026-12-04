# NV-99 — Alta del negocio: publicar al momento y consentimiento que se puede desmarcar

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en teléfono del alta (2026-12-03, Borre, `main` en `9377684`). **Origen: Figma (Boceto 2).** Frames: 46_NegVerif y 47_NegListo. Rama `feat/nv-99-publicar-consentimiento`. **Implementada (2026-12-03) y probada en teléfono (2026-12-04, `docs/pruebas-telefono.md` #71); falta la firma.**

## 1. Objetivo

Que el último paso del alta publique el negocio en vez de fallar con «Recurso no encontrado», que la pantalla final diga lo que de verdad pasó y que la casilla de consentimiento se pueda desmarcar mientras no se haya subido nada.

## 2. Alcance / No-alcance

### Lo que se vio

- «Enviar solicitud» falla con «Recurso no encontrado» (404). La app llama a `POST /negocios/{id}/enviar-revision`, que el backend retiró en su nv-105. La ruta nueva es `POST /negocios/{id}/publicar`: deja el negocio `aprobado` y visible al momento, sin revisión de un administrador.
- 47_NegListo dice «Solicitud enviada» y «Revisamos tus datos y documentos en 24 a 48 horas», con un paso «Revisión de Wherever» en proceso. Con `publicar` ya no hay revisión.
- En 46_NegVerif, la casilla «Acepto que Wherever reciba mi INE…» no se puede desmarcar. Al marcarla, la app manda en ese momento `POST /usuarios/yo/consentimientos` con `datos_negocio`, y la API solo agrega consentimientos: no hay forma de deshacerlo.
- El texto de la casilla termina con «Puedo retirarlo en Privacidad», pero ni la pantalla de Privacidad ni `PATCH /usuarios/yo/privacidad` tienen `datos_negocio`. La promesa no se cumple.

### Historias y criterios de aceptación

- [x] «Publicar mi negocio» llama a `POST /negocios/{id}/publicar`. Con 200, el negocio queda `aprobado` y se abre 47_NegListo.
- [x] 422 muestra la lista de lo que falta tal cual, como antes (nv-34). 409 `alta_cerrada` (ya publicado) recarga el alta.
- [x] 47_NegListo con el negocio `aprobado`: «¡Tu negocio ya está publicado!», «Los clientes ya pueden encontrarlo en Wherever» y los cuatro pasos en «Listo» (cuenta, datos, documentos y publicación), sin «Revisión de Wherever» (D-99a).
- [x] Un negocio que quedó `en_revision` antes del cambio del backend sigue viendo la pantalla de solicitud enviada, y uno `rechazado`, la de cambios pedidos.
- [x] La casilla de consentimiento se puede marcar y desmarcar libremente mientras no se haya subido ningún documento. Marcarla ya no llama a la API (D-99b).
- [x] Al subir el primer documento, la app registra el consentimiento (`POST /usuarios/yo/consentimientos` con `datos_negocio`) y luego sube el archivo. Si el registro falla, el archivo no se sube y se muestra el error.
- [x] Con el consentimiento ya registrado (en esta sesión o porque el negocio ya tiene documentos), la casilla queda marcada y desactivada, con la nota «Tu consentimiento quedó registrado al subir tu primer documento».
- [x] El texto de la casilla ya no dice «Puedo retirarlo en Privacidad» (D-99c).

### Decisiones

- **D-99a — publicar al momento, como el backend.** La app sigue al backend (nv-105): no hay revisión de un administrador y `verificado` sigue en `false`. Las palabras de 46 y 47 cambian de «solicitud» a «publicar». El botón «Editar mi solicitud» se queda para los negocios `rechazado` que ya existían.
- **D-99b — consentimiento al usarlo, no al marcar.** La casilla es local hasta que se sube el primer documento, porque ahí la API lo exige (422 `consentimiento_requerido`). Así el dueño puede cambiar de opinión antes de entregar nada. Una vez registrado no se puede desmarcar desde la app, porque la API no permite retirarlo.
- **D-99c — no prometer lo que no existe.** Se quita «Puedo retirarlo en Privacidad» mientras la API no permita retirar `datos_negocio`. Retirarlo (y qué pasa con la INE y el comprobante ya subidos) se pide aparte al backend.

### No-alcance

- Retirar el consentimiento `datos_negocio` después de registrarlo: necesita una ruta del backend (D-99c).
- Cambios en `PUT /negocios/{id}/cuenta-deposito`, documentos o pasos 2 a 5.

### Estados

46: casilla libre, casilla registrada (desactivada con nota), registrando y subiendo, error al registrar. 47: publicado, en revisión (heredado) y rechazado.

### Depende de

nv-34 y nv-55 (en `main`); backend nv-105 (`publicar`) en staging.

## 3. Contratos (API y navegación)

Copiado en `docs/routes.md` («Contrato de publicar el negocio»):

- `POST /api/v1/negocios/{id}/publicar` → 200 con el negocio `aprobado`, `paso_alta: 6`; 422 con la lista de lo que falta; 409 `alta_cerrada` si ya está publicado. Reemplaza a `enviar-revision`, que se retira.
- `POST /api/v1/usuarios/yo/consentimientos` sin cambios; solo cambia **cuándo** se llama.

Sin rutas de navegación nuevas.

## 4. Modelo de datos

Sin Room. En `OnboardingUiState`, `dataConsent` pasa a ser la casilla local y `consentSent` dice si ya se registró en la API.

## 5. Seguridad y privacidad

- El consentimiento se registra solo cuando se va a entregar un documento (D-99b), y la pantalla deja de prometer un retiro que no existe (D-99c).
- Sin cambios en cómo se suben, cifran o registran los documentos.

## 6. Tests / Gates

- Data: `BusinessOnboardingRepositoryImplTest`: `publicar` con 200 (`aprobado`) y 422 con la lista.
- Unit: `BusinessOnboardingViewModelTest`: la casilla se marca y desmarca sin llamar a la API; el primer documento registra el consentimiento y luego sube; si el registro falla, no sube; con consentimiento registrado (en la sesión o por documentos guardados) la casilla no se desmarca; publicar abre 47 con el negocio `aprobado`.
- UI: capturas `47_neg_listo` (publicado), `47_neg_listo_revision` (heredado), `46_neg_verif` (casilla registrada) y `46_neg_verif_sin_documentos` (casilla libre).
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes.
- Teléfono: alta completa de un negocio QA contra staging hasta 47 publicado; marcar y desmarcar la casilla antes de subir; ver la casilla desactivada después del primer documento.

## 7. Plan de entrega

Un PR: "fix(nv-99): alta del negocio: publicar al momento y consentimiento que se puede desmarcar". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-04): compuertas locales verdes (1128 pruebas JVM, 0 fallos; detekt con JDK 17) y prueba en el Samsung SM-A315G (`docs/pruebas-telefono.md` #71). Falta la firma de Osmar, en especial D-99a (sin revisión de un administrador, como el backend) y D-99b.
