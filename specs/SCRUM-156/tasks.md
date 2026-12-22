# Tasks — HU-37 SCRUM-156 auditar neumáticos entregados a reparación

- [x] T0 — Confirmar las respuestas a las preguntas abiertas antes de implementar (respondidas el 2026-12-22; ver historia-usuario.md). Archivos: —. Cubre: —.
- [x] T1 — `NeumaticoApi.buscarEnReparacion` + DTO, implementación y consulta paginada con marca. Archivos: `neumaticos/{api,service,repository}/*`. Cubre: CA3, CA4, CA7. (Con `Pageable.unpaged(sort)` devuelve todos, para el orden por fecha.)
- [x] T2 — Interfaz nombrada `trazabilidad.api` con `EnvioReparacionApi.ultimosEnvios` + DTO, implementación y consulta por lote. Archivos: `trazabilidad/{api,service,repository}/*`. Cubre: CA3.
- [x] T3 — Servicio de `reparacion` (servicio activo o 404, `sort` con lista blanca `numeroSerie|fechaEnvio` → 400, orden por fecha en memoria, ensamblado de filas) y `GET .../{publicId}/neumaticos` con `hasRole('LECTOR')`. Archivos: `reparacion/{service,controller,repository,domain/dto}/**`. Cubre: CA3, CA5, CA6, CA7.
- [x] T4 — Tests backend (fixtures, servicio, `@WebMvcTest` + REST Docs, integración con roles reales y RLS, `ModularityTests`). Archivos: `src/test/java/**`. Cubre: CA3 a CA7.
- [x] T5 — Abrir `/repairs` a todos los niveles y pasar `renderTireDetail` desde el router. Archivos: `lib/access.ts`, `app/router.tsx`. Cubre: CA8.
- [x] T6 — Requests y hooks de servicios paginados y neumáticos de un servicio. Archivos: `features/repairs/{api,hooks}/*`. Cubre: CA8.
- [x] T7 — Página "Reparaciones" con lista de servicios y panel del servicio (columnas Serie y Enviado ordenables). Archivos: `features/repairs/{components,pages}/*`. Cubre: CA8, CA9.
- [x] T8 — Textos es/en. Archivos: `lib/i18n/locales/{es,en}/repairs.json`. Cubre: CA8, CA9.
- [x] T9 — Fila del `GET` en 2.10. Archivos: `docs/Seguridad/seguridad.md`. Cubre: CA6.
