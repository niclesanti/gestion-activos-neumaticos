# Tasks — HU-39 SCRUM-157 ingresar neumático a centro de almacenamiento

- [x] T1 — Migración `V21` con columnas y CHECK del evento de stock. Archivos: `db/migration/V21__eventos_stock.sql`. Cubre: CA6.
- [x] T2 — Método de dominio de ingreso y búsqueda con bloqueo del neumático. Archivos: `neumaticos/domain/entity/Neumatico.java`, `neumaticos/repository/NeumaticoRepository.java`. Cubre: CA5, CA7, CA8.
- [x] T3 — `ingresarNeumatico` en el puerto, DTO de destino e implementación con bloqueo ordenado de centros. Archivos: `neumaticos/api/*`, `almacenamiento/service/StockCentroAlmacenamientoImpl.java`. Cubre: CA5, CA8.
- [x] T4 — Evento `NeumaticoIngresadoAStock`, `EventoStock` y su listener. Archivos: `neumaticos/event/*`, `trazabilidad/{domain/entity,listener}/*`. Cubre: CA6.
- [x] T5 — Servicio `ingresarACentro` (validaciones 404/409) y endpoint `PUT` con `hasRole('EDITOR')`. Archivos: `neumaticos/{service,controller,domain/dto}/**`. Cubre: CA5, CA7, CA8, CA9.
- [x] T6 — Tests backend (fixtures, dominio, servicio, `@WebMvcTest` + REST Docs, integración con roles reales y stock de origen/destino, listener, `ModularityTests`). Archivos: `src/test/java/**`. Cubre: CA5 a CA9.
- [x] T7 — Acción `tires.store`, request y hook de la mutación. Archivos: `lib/access.ts`, `features/tires/{api,hooks}/*`. Cubre: CA9, CA10.
- [x] T8 — Acción "Ingresar a centro" en la ficha (habilitada/deshabilitada según situación) y `StoreTireDialog`. Archivos: `features/tires/components/*`. Cubre: CA10, CA11.
- [x] T9 — Textos es/en. Archivos: `lib/i18n/locales/{es,en}/tires.json`. Cubre: CA10, CA11.
- [x] T10 — Fila del `PUT` en 2.10. Archivos: `docs/Seguridad/seguridad.md`. Cubre: CA9.
- [x] T11 — `publicId` del centro actual en la ficha y comparación por identificador en el diálogo. Archivos: `neumaticos/api/UbicacionOperativaDTO.java`, `almacenamiento/service/UbicacionCentroProveedor.java`, `features/tires/{api,components}/*`. Cubre: CA12.
- [x] T12 — `GET /centros-almacenamiento?page=` paginado con domicilio, sin tocar el `GET` sin parámetros. Archivos: `almacenamiento/**`, `common/**`, tests, `docs/Seguridad/seguridad.md`. Cubre: CA12, CA13.
- [x] T13 — Diálogo con alto fijo, scroll y "Mostrar más". Archivos: `features/tires/{api,hooks,components}/*`. Cubre: CA12, CA13.
- [x] T14 — `ENVIO_STOCK` en el historial y refresco tras ingresar. Archivos: `trazabilidad/**`, `features/tires/{lib,hooks}/*`, i18n, tests. Cubre: CA14.
