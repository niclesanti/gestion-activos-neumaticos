# Tasks — HU-36 SCRUM-155 enviar neumático a un servicio de reparación

- [x] T0 — Confirmar que la rama incluye SCRUM-157 (pregunta abierta 1). Archivos: —. Cubre: —.
- [x] T1 — Migración `V23` con columnas y CHECK del evento de envío. Archivos: `db/migration/V23__eventos_envio_reparacion.sql`. Cubre: CA7, CA8.
- [x] T2 — Método de dominio del envío en `Neumatico`. Archivos: `neumaticos/domain/entity/Neumatico.java`. Cubre: CA5, CA6, CA9.
- [x] T3 — Puerto `EnvioServicioReparacion` + DTO e implementación con bloqueo del servicio; consultas del repositorio. Archivos: `neumaticos/api/*`, `reparacion/{service,repository}/*`. Cubre: CA5.
- [x] T4 — Evento `NeumaticoEnviadoAReparacion`, `TipoReparacion`, `EventoEnvioReparacion` y su listener. Archivos: `neumaticos/event/*`, `trazabilidad/{domain/entity,listener}/*`. Cubre: CA7.
- [x] T5 — Servicio `enviarAReparacion` (404/409, retiro del centro) y endpoint `PUT` con `hasRole('EDITOR')`. Archivos: `neumaticos/{service,controller,domain/dto}/**`. Cubre: CA5, CA6, CA8, CA10, CA11, CA12.
- [x] T6 — `GET /servicios-reparacion` con `ServicioReparacionListadoDTO` y, paginado (`?page=`, como centros), `ServicioReparacionOpcionDTO`. Archivos: `reparacion/{controller,service,domain/dto}/**`. Cubre: CA13.
- [x] T7 — Tests backend (fixtures, dominio, servicio, `@WebMvcTest` + REST Docs, integración con roles reales, contador y stock, listener, `ModularityTests`). Archivos: `src/test/java/**`. Cubre: CA5 a CA12.
- [x] T8 — Acción `tires.repair`, requests, schema y hooks. Archivos: `lib/access.ts`, `features/tires/{api,hooks,schemas}/*`. Cubre: CA12, CA13.
- [x] T9 — Acción "Enviar a reparación" en la ficha y `SendToRepairDialog`. Archivos: `features/tires/components/*`. Cubre: CA13, CA14.
- [x] T10 — Textos es/en. Archivos: `lib/i18n/locales/{es,en}/tires.json`. Cubre: CA13, CA14.
- [x] T11 — Filas del `PUT` y del `GET` en 2.10. Archivos: `docs/Seguridad/seguridad.md`. Cubre: CA12.
