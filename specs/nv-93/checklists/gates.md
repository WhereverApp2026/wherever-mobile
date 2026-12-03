# Checklist — NV-93 — Mensajes con amigos a un toque

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador con evidencia (Osmar, 2026-12-02).

- [x] `./gradlew assembleDebug` y lint (ktlint, detekt, Android Lint) sin errores
- [x] Unitarias, Data, Security y Arquitectura verdes
- [x] Cobertura ≥45% (`koverVerifyDebug`)
- [x] Capturas regrabadas a propósito (10_Inicio y 11_Inicio_Amigos) y nuevas (`mensajes`)
- [x] Sin secretos ni datos personales en logs
- [x] Probado en teléfono (Redmi 22101320G contra staging, 2026-12-02): botón de Inicio → Mensajes → ChatAmigo con Diego, y la burbuja de 24_Amigos abre el chat con Borre. Falta ver el número con mensajes sin leer reales (QA B escribe a QA A).
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
