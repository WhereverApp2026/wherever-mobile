# Checklist — NV-95 — CI del PR en paralelo

> Trazabilidad: `spec §1-§7 ↔ plan §1-§5 ↔ task T1-T3`. Estado: borrador (2026-12-02).

- [x] Ninguna compuerta de la constitución §8 quitada ni pasada a advisory
- [x] El check requerido se sigue llamando `gates (constitución §8)`
- [x] actionlint y `yaml.safe_load` sin hallazgos
- [x] `scripts/check_specs.sh`, `scripts/check_sdd.sh` y `scripts/critic-guardrails.sh` en verde
- [ ] `gates (constitución §8)` en verde en el PR con la duración medida
- [x] Sin secretos nuevos; permisos `contents: read`
- [x] `Memoria.md` actualizada
- [ ] Aprobación: Revisor Osmar — fecha:
