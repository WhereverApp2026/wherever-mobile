# NV-96 — Alta del negocio: número de la dirección, errores con su campo y autollenado de la ubicación

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en teléfono de nv-71 (2026-12-02, Samsung SM-A315G, cuenta Borre). **Origen: Figma (Boceto 2).** Frame: 44_NegUbic. Rama `fix/nv-96-ubicacion-alta`.

## 1. Objetivo

Que el paso 2 del alta (44_NegUbic) se pueda guardar: hoy siempre falla con «Datos inválidos». Y que «Estoy en mi negocio» llene la dirección.

## 2. Alcance / No-alcance

### Lo que se vio

- Con «Rio Guadalquivir #39» en «Calle y número» y todos los campos llenos, `PATCH /negocios/{id}/alta/2` responde 422 «debe tener de 1 a 80 caracteres». El backend exige `calle`, `numero`, `colonia`, `municipio` y `estado` de 1 a 80 caracteres y `cp` de 5 dígitos (`validateAddress`, `internal/negocios/import.go`). La pantalla tiene un solo campo «Calle y número» y la app lo mandaba entero como `calle`, con `numero` vacío.
- El aviso no dice qué campo falta: la app muestra solo `mensaje` y descarta `campo`.
- El dueño pidió que «Estoy en mi negocio» llene los campos.

### Historias y criterios de aceptación

- [x] «Calle y número» se separa al guardar: el número es el último bloque con dígitos (con o sin «#», «No.» o «Núm.») o «S/N» (D-96a). «Rio Guadalquivir #39» → `calle` «Rio Guadalquivir», `numero` «39».
- [x] Sin número, «Continuar» queda desactivado y el campo explica cómo escribirlo. También pide estado y C.P. de 5 dígitos, que la API exige.
- [x] Al retomar un alta guardada, «Calle y número» muestra calle y número juntos, para que al volver a guardar no se pierda el número.
- [x] Un 422 del alta muestra el campo: «Calle y número: debe tener de 1 a 80 caracteres» (D-96b). Lo que no es de la dirección se muestra como antes.
- [x] «Estoy en mi negocio» guarda la ubicación y llena los campos de la dirección que estén vacíos con `Geocoder` (D-96c). Lo que ya escribió el dueño no se toca; todo queda editable.
- [x] Sin `Geocoder` en el teléfono o sin resultado, solo se guarda la ubicación, como hoy.

### Decisiones

- **D-96a — un solo campo, como Figma.** No se agrega un campo «Número»: se separa al guardar. «S/N» es válido (la API acepta cualquier texto de 1 a 80). El número puede llevar letra o interior: «12B», «120-3».
- **D-96b — nombres de campo.** Se usa la etiqueta del campo que ve el dueño: `calle` y `numero` → «Calle y número», `colonia` → «Colonia», `municipio` → «Municipio», `estado_republica` → «Estado», `cp` → «C.P.». Lo que no es de la dirección se muestra como antes.
- **D-96c — autollenado sin pisar.** `Geocoder` (plataforma Android, sin librería nueva) a partir del punto guardado: `thoroughfare` + `subThoroughfare` → calle y número; `subLocality` → colonia; `locality` o `subAdminArea` → municipio; `adminArea` → estado; `postalCode` → C.P. Solo se llenan campos vacíos.

### No-alcance

- Mapa para mover el punto (D-34a).
- Buscar una dirección escrita para sacar su punto.
- Los borradores duplicados al reabrir el alta (token sin el rol tras `POST /negocios`): queda en `docs/pendientes.md`.

### Estados

Localizando (como hoy), ubicación guardada con dirección llenada, ubicación guardada sin dirección, sin número (campo con ayuda), error con campo.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- Sin rutas nuevas. `PATCH /negocios/{id}/alta/2` con `direccion {calle, numero, colonia, municipio, estado, cp}` y `ubicacion`; 422 con `campos[{campo, mensaje}]`.

## 4. Modelo de datos

Sin Room. `splitStreetNumber()` y `Address.complete` en el dominio del alta. `AddressLookup` (dominio) y `GeocoderAddressLookup` (datos).

## 5. Seguridad y privacidad

`Geocoder` manda las coordenadas del negocio al servicio de geocodificación del teléfono (Google). Son las del local, que el dueño ya decidió publicar en su ficha; no se registran ni se guardan aparte. Nada en logs.

## 6. Tests / Gates

- Unit: `splitStreetNumber` (con «#», «No.», «S/N», letra, sin número, solo número); `Address.complete`; ViewModel: autollenado sin pisar, sin resultado, 422 con nombre de campo.
- Data: `BusinessOnboardingRepositoryImplTest`: el paso 2 manda `calle` y `numero` separados; al leer un alta se juntan.
- Security: `ArchitectureTest` y `SourceSecurityTest` verdes.
- Teléfono: el paso 2 se guarda con «Calle y número» y avanza a 45_NegOper; «Estoy en mi negocio» llena los campos.

## 7. Plan de entrega

Un PR: "fix(nv-96): alta del negocio: número de la dirección, errores con su campo y autollenado". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-12-02): compuertas locales (1028 pruebas JVM, 0 fallos; capturas `44_neg_ubic_*` regrabadas) y prueba en el Samsung (`docs/pruebas-telefono.md` #53); falta la firma de Osmar.
