# NV-100 — Alta del negocio: renovar la sesión cuando el backend agrega el rol de comerciante

> En curso el 2026-12-04 en `feat/nv-100-renovar-token-comerciante` (Borre). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [ ] 2. `SessionRefresher` compartido por el `Authenticator` y el alta (D-100a)
- [ ] 3. Renovar tras `requiere_refresh` y reintentar si falla (D-100b)
- [ ] 4. Compuertas y prueba en teléfono
- [ ] 5. `Memoria.md`

## T2 — Pruebas
- [ ] Unit: `SessionRefresherTest` y `TokenRefreshAuthenticatorTest`.
- [ ] Unit: ViewModel (renueva, no renueva, error y reintento).
- [ ] Data: `activateMerchant`.
- [ ] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
