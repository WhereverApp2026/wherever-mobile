# NV-94 — Iniciar el plan completo

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Base: `specs/nv-30/spec.md` (D-30k: 15_Llegar y 18_Navegando con `GET /geo/ruta`).
> Contrato revisado el 2026-12-02 con `wherever-backend/docs/endpoints.md` (`origin/main`, tras nv-103): `GET /geo/ruta` da **un tramo** (`desde`, `hasta`, `modo`), sin paradas intermedias; 60 por hora por persona (`ruta`).

## 1. Objetivo

Iniciar todo el plan de una vez desde 39_Plan: ver en un solo mapa la ruta encadenada (mi ubicación → parada 1 → parada 2 → …) con el total y cada tramo, y navegar parada por parada sin volver al detalle: al llegar a una, registrar la llegada (nv-30) y seguir a la siguiente.

## 2. Alcance / No-alcance

### Historias y criterios de aceptación

**HU.** Como usuario quiero iniciar mi plan completo y ver toda la ruta junta.

- [ ] 39_Plan muestra «Iniciar plan» cuando el plan tiene paradas.
- [ ] «Tu recorrido» dibuja en un mapa los tramos encadenados desde mi ubicación, con pines numerados, el tiempo y la distancia total y los de cada tramo.
- [ ] Puedo cambiar el modo (A pie, Coche, Bus) para todo el recorrido; empieza en la movilidad del plan (bici → a pie, como D-30k).
- [ ] Un tramo `fuente: estimada` se dibuja punteado y se avisa «tiempo aproximado»; no se inventan pasos.

**HU.** Como usuario quiero que la navegación siga sola a la siguiente parada.

- [ ] «Empezar» pide la ubicación precisa (solo en ese momento, como D-30k) y abre la navegación del tramo actual.
- [ ] Al llegar a una parada (≤ 30 m) se ofrece «Registrar mi llegada» (ArrivalRoute de nv-30) y «Siguiente parada»; tras 26_CheckinOk, «Ir a la siguiente parada» vuelve a la navegación ya en el tramo siguiente.
- [ ] En la última parada la navegación termina con «Terminar plan».

### UI

| Frame | Contenido |
|---|---|
| `39_Plan` | Botón «Iniciar plan» bajo el resumen. |
| `Tu recorrido` (nuevo, estilo 14_MapaFull) | Mapa con todos los tramos y pines numerados; total; lista de tramos («Tú → 1 · 12 min · 900 m»); pestañas de modo; «Empezar». |
| `18_Navegando` (en modo plan) | Lo de nv-30 más «Parada N de M», y al llegar «Registrar mi llegada» / «Siguiente parada» o «Terminar plan». |

Colores y tipografía desde `core/designsystem`; textos en `strings.xml`; áreas táctiles de 48 dp.

### Estados

| Estado | Comportamiento |
|---|---|
| Cargando | Esqueleto en la hoja mientras llegan los tramos. |
| Vacío | Plan sin paradas: no hay «Iniciar plan». |
| Error | Un tramo falla (red, 429): mensaje y «Reintentar»; no se dibuja un recorrido a medias. |
| Sin permiso | Como 15_Llegar: se pide la ubicación aproximada para ver el recorrido. |
| Sin red | Error con reintento; sin navegación. |
| Éxito | Recorrido dibujado; navegación por tramos. |

### Dudas abiertas

Ver §3, «Decisiones», pendientes de Osmar.

### No-alcance

- Cambios de backend: no hay ruta con varias paradas; se piden los tramos por separado (D-94a).
- Navegación en segundo plano o con la pantalla apagada (nv-30: ubicación solo en primer plano).
- Recordar en el teléfono en qué parada va la persona: el recorrido vive en memoria mientras está abierto.

## 3. Contratos (API y navegación)

### Endpoints

| Método | Ruta | Uso |
|---|---|---|
| GET | `/geo/ruta?desde=&hasta=&modo=` | Un tramo por par: ubicación → parada 1, 1 → 2, … (backend nv-102 y nv-103). |
| GET | `/planes/{id}` | Paradas y orden. |
| GET | `/lugares/{id}` | Coordenadas de cada parada. |
| POST | `/checkins` | Lo hace ArrivalRoute (nv-30), sin cambios. |

### Navegación

- `PlanRoute` → «Iniciar plan» → `PlanTripRoute(id)` (Tu recorrido) → «Empezar» → `PlanTripNavigateRoute(id, mode)`.
- `PlanTripNavigateRoute` → al llegar → `ArrivalRoute` → «Ir a la siguiente parada» vuelve con `popFrom` y la navegación avanza.
- Rutas nuevas en `docs/routes.md`.

### Decisiones (propuestas, pendientes de Osmar)

- **D-94a Tramos en paralelo.** `GET /geo/ruta` no acepta paradas intermedias: la app pide los tramos a la vez (como mucho 4, `PLAN_MAX_STOPS`) y los une en orden. Con 60 por hora por persona alcanzan de sobra; cada recálculo en la navegación pide solo el tramo actual.
- **D-94b Entrada.** «Iniciar plan» es el botón principal bajo el resumen de 39_Plan; abre «Tu recorrido» antes de navegar, para ver todo junto y elegir el modo.
- **D-94c Desde la parada 1.** El recorrido empieza en la parada 1; en la navegación, «Siguiente parada» permite saltar una.
- **D-94d Llegada.** Al llegar no se abre el check-in solo: la persona elige «Registrar mi llegada» o «Siguiente parada».

## 4. Modelo de datos

Sin Room: el recorrido (tramos, parada actual) vive en memoria en el ViewModel. `PlanTrip` (dominio) = paradas en orden + tramos `Directions` de nv-30.

## 5. Seguridad y privacidad

- Ubicación solo en primer plano; la precisa solo al tocar «Empezar» (D-30k). Nada en disco ni en logs.
- Las coordenadas solo viajan en la consulta de `GET /geo/ruta`; el log de red redacta la URL.
- Sin tokens ni datos personales en logs; solo HTTPS (constitución §6).

## 6. Tests / Gates

- Unit: unir tramos (total, orden, estimada si alguno lo es), avance a la siguiente parada, estados del recorrido y de la navegación (`PlanTripTest`, `PlanTripViewModelsTest`).
- Data: los tramos se piden en paralelo contra MockWebServer con el contrato de `GET /geo/ruta` y un fallo de un tramo da error (`PlanTripRepositoryTest`).
- Security: la ubicación no sale en el log ni se guarda (`PlanTripSecurityTest`).
- Capturas de «Tu recorrido» y de la navegación en modo plan.
- Cobertura ≥ 45 % (`CHECKLIST_PR.md`).

## 7. Plan de entrega

Slice propio: rama `feat/nv-94-iniciar-plan`. Ver `plan.md`, `task.md` y `checklists/gates.md`. Prueba en teléfono contra staging pendiente (`docs/pruebas-telefono.md`).

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (2026-12-02), decisiones D-94a a D-94d pendientes de Osmar.
