# NV-100 — Alta del negocio: renovar la sesión cuando el backend agrega el rol de comerciante

> Implementada el 2026-12-04 en `feat/nv-100-renovar-token-comerciante` (Borre). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. `SessionRefresher` compartido por el `Authenticator` y el alta (D-100a)
- [x] 3. Renovar tras `requiere_refresh` y reintentar si falla (D-100b)
- [x] 4. Compuertas (verdes el 2026-12-07) y prueba en teléfono (#79, 2026-12-07)
- [x] 5. `Memoria.md`

## T2 — Pruebas
- [x] Unit: `SessionRefresherTest` y `TokenRefreshAuthenticatorTest`.
- [x] Unit: ViewModel (renueva, no renueva, error y reintento).
- [x] Data: `activateMerchant`.
- [x] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
