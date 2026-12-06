# Tasks — SCRUM-154 (HU-33)

CA5 y CA6 están diferidos (ver historia): ninguna task los cubre.

- [ ] T1 — Migración `V21`: SELECT del historial para los tres roles y función de auditores. Archivos: `db/migration/V21__historial_neumaticos.sql`. Cubre: CA1, CA7.
- [ ] T2 — Consulta paginada del historial con orden fijo. Archivos: `trazabilidad/repository/EventoNeumaticoRepository.java`. Cubre: CA1.
- [ ] T3 — Resolver el id interno de un neumático activo por `publicId`. Archivos: `neumaticos/api/NeumaticoApi.java`, `neumaticos/service/NeumaticoApiImpl.java`. Cubre: CA1.
- [ ] T4 — `AuditoresResolverImpl` vía la función `SECURITY DEFINER`. Archivos: `usuarios/service/AuditoresResolverImpl.java`, `usuarios/repository/*`. Cubre: CA7.
- [ ] T5 — DTO y mapper por subtipo. Archivos: `trazabilidad/domain/dto/EventoNeumaticoDTO.java`, `trazabilidad/mapper/EventoNeumaticoMapper.java`. Cubre: CA2, CA3, CA4, CA7.
- [ ] T6 — Servicio del historial (404, página, orden, firmantes por página). Archivos: `trazabilidad/service/HistorialNeumaticoService{,Impl}.java`. Cubre: CA1, CA7.
- [ ] T7 — Controlador `GET /api/v1/neumaticos/{publicId}/eventos` paginado, con REST Docs. Archivos: `trazabilidad/controller/HistorialNeumaticoController.java`. Cubre: CA1–CA4, CA7.
- [ ] T8 — Tests backend: unitarios, `@WebMvcTest` (página, tamaño máximo, sort ignorado) e integración por rol contra PostgreSQL. Archivos: `src/test/**`. Cubre: CA1–CA4, CA7.
- [ ] T9 — Instalar `npx shadcn@latest add trace spinner` (sin sobrescribir `collapsible`). Archivos: `components/ui/{trace,spinner}.tsx`. Cubre: CA1.
- [ ] T10 — Tipo, request e infinite query del historial. Archivos: `features/tires/api/tires-api.ts`, `features/tires/hooks/use-tire-history.ts`. Cubre: CA1.
- [ ] T11 — Mapa tipo → presentación con fallback genérico. Archivos: `features/tires/lib/tire-event-types.ts`. Cubre: CA2, CA3, CA4.
- [ ] T12 — Pestañas Ficha/Historial, línea de tiempo `Trace`, estados y "Mostrar más". Archivos: `features/tires/components/{tire-detail-dialog,tire-history}.tsx`. Cubre: CA1–CA4, CA7.
- [ ] T13 — Textos es/en. Archivos: `lib/i18n/locales/{es,en}/tires.json`. Cubre: CA1–CA4, CA7.
- [ ] T14 — Documentar endpoint, SELECT y función. Archivos: `docs/Seguridad/seguridad.md`. Cubre: CA1, CA7.
