# Design — HU-37 SCRUM-156 auditar neumáticos entregados a reparación

Decisiones del humano (2026-12-22) incorporadas: página propia abierta al Lector; detalle ordenable por serie y por fecha de envío; sin comentario ni usuario por fila; total del detalle = neumáticos contados y de la tarjeta = contador del servicio; envío sin evento se lista con tipo y fecha "—".

## 1. Contrato

**`GET /api/v1/servicios-reparacion/{publicId}/neumaticos?page=&size=`** — `hasRole('LECTOR')`. 200 `Page<NeumaticoEnReparacionDTO>` vía `PaginacionConfig` (10 / 20, `VIA_DTO`), `sort` con lista blanca `numeroSerie` (por defecto, asc) o `fechaEnvio` (`asc`/`desc`); otro campo responde 400 `ParametroInvalidoException`; solo se toma el primer criterio; desempate fijo por serie y `publicId` y los sin evento siempre al final (ver 1.1). Fila: `{ publicId, numeroSerie, marca, estadoActual, tipoReparacion, fechaEnvio }`; `tipoReparacion`/`fechaEnvio` pueden ser `null` (evento aún no registrado). Errores: 401; 404 servicio inexistente o con baja lógica.

**Por qué esos datos**: serie y marca identifican físicamente la cubierta para contrastar con el remito del proveedor (el neumático no tiene medida en el modelo); el estado técnico dice con qué entró; tipo y fecha (del `ENVIO_REPARACION`) dicen qué se pidió y desde cuándo está afuera, que es lo que permite detectar demoras y discrepancias. Comentario y usuario quedan en el historial de la ficha.

Orquesta `reparacion` (dueño de la ruta), solo lectura:

1. Busca el servicio activo por `publicId`; 404 si no está.
2. `NeumaticoApi.buscarEnReparacion(servicioId, pageable)` (nuevo): neumáticos con ese `servicio_reparacion_id`, situación `EN_REPARACION` y sin baja lógica, con la marca en la misma consulta. Devuelve `Page<NeumaticoEnServicioDTO>` (`neumaticos.api`: id interno, `publicId`, serie, marca, estado como `String`).
3. `EnvioReparacionApi.ultimosEnvios(servicioId, neumaticoIds)` (nuevo, `trazabilidad.api`): una consulta por página que devuelve, por neumático, el último `ENVIO_REPARACION` a ese servicio → `Map<Long, EnvioReparacionResumenDTO(tipoReparacion, fecha)>`.
4. Ensambla las filas; el id interno no sale del backend.

Dependencias resultantes: `reparacion → neumaticos.api` (ya existe) y `reparacion → trazabilidad.api` (nueva); `trazabilidad` no depende de `reparacion`: sin ciclos.

**Frontend** — página `/repairs` ("Reparaciones"), mismo esquema que `StoragePage` (HU-40): a la izquierda la lista paginada de servicios activos (`GET /servicios-reparacion?page=`: nombre, domicilio, `Badge` "N en reparación"), el primero elegido por defecto; a la derecha el panel del servicio: nombre, domicilio, total grande (`totalElements`), `Table` con Serie (ordenable) | Marca | Estado (`Badge`) | Tipo de reparación (`Badge` con ícono lucide por tipo, como los chips del envío) | Enviado (ordenable; fecha + "hace N días" con `date-fns`, `Tooltip` con fecha y hora; "—" sin evento) con `SortableTableHead`; cambiar de orden vuelve a la página 0, `Skeleton` al cargar, `Empty` sin neumáticos o con error (reintentar), `TablePagination`. La fila abre la ficha vía `renderTireDetail` que compone `router.tsx`. Query keys bajo `["tires","repairs",…]` para que enviar, ingresar o montar (invalidan `["tires"]`) refresquen el panel. Se quita `ROUTES.repairs` de `ROUTE_ACCESS` (abierta a todos). Reutiliza `table`, `badge`, `empty`, `skeleton`, `tooltip`, `button`, `TablePagination`, `PageHeader`, `EmptyState`: nada que instalar.

### 1.1 Orden por fecha de envío (decisión del implementer)

La fecha vive en el evento `ENVIO_REPARACION` de `trazabilidad`, que `neumaticos` no puede consultar (módulos separados, sin joins entre ellos) y que no se persiste en el neumático. Resolución:

- **`sort=numeroSerie,<dir>`**: la base ordena y pagina (`numeroSerie` + desempate `publicId`); el lote de eventos de la página se pide una sola vez.
- **`sort=fechaEnvio,<dir>`**: `NeumaticoApi.buscarEnReparacion(servicioId, Pageable.unpaged(sort serie, publicId))` trae todos los neumáticos del servicio, `ultimosEnvios` resuelve sus envíos en una consulta, se ordenan en memoria (sort estable: a igual fecha queda el orden por serie) con los sin evento al final en ambas direcciones y se corta la página con `PageImpl` (total exacto). Es viable porque el universo es acotado: los neumáticos que un servicio tiene afuera ahora (decenas), no el historial.
- No requiere decisión de producto ni migración. Si el volumen por servicio creciera mucho, el camino sería guardar la fecha del envío vigente en `neumaticos` (alternativa descartada abajo).
- Orden estable entre páginas en ambos modos; el último envío de un neumático a ese servicio gana si fue enviado más de una vez.

## 2. Archivos

Backend (`.../gestion_neumaticos/`):

- `neumaticos/api/{NeumaticoApi,NeumaticoEnServicioDTO}.java` — método y DTO (con `Pageable.unpaged(sort)` devuelve todos, para el orden por fecha).
- `neumaticos/service/NeumaticoApiImpl.java`, `neumaticos/repository/NeumaticoRepository.java` — consulta paginada con marca.
- `trazabilidad/api/{package-info,EnvioReparacionApi,EnvioReparacionResumenDTO}.java` — interfaz nombrada `api`.
- `trazabilidad/service/EnvioReparacionApiImpl.java`, `trazabilidad/repository/EventoNeumaticoRepository.java` — último envío por lote.
- `reparacion/domain/dto/NeumaticoEnReparacionDTO.java` — fila de la respuesta.
- `reparacion/domain/OrdenNeumaticosEnReparacion.java` — lista blanca del `sort`.
- `reparacion/{service,controller,repository}/**` — consulta del servicio activo, ensamblado y `GET`.

Frontend (`src/`):

- `lib/access.ts` — `/repairs` abierta a todos los niveles.
- `app/router.tsx` — pasa `renderTireDetail` a `RepairsPage`.
- `features/repairs/api/repairs-api.ts` — servicios paginados y neumáticos de un servicio.
- `features/repairs/hooks/{use-repair-services,use-service-tires}.ts` — queries.
- `features/repairs/components/{repair-service-list,service-repair-load}.tsx` — lista y panel.
- `features/repairs/pages/repairs-page.tsx` — reemplaza el placeholder.
- `lib/i18n/locales/{es,en}/repairs.json` — textos (se quita `empty`); tipos y estados se leen de `tires:`.

Docs: `docs/Seguridad/seguridad.md` 2.10 (fila del `GET`).

## 3. Migración

Ninguna. Lectura sobre tablas con `SELECT` y RLS para los tres roles (`V10`, `V17`, `V22`); el índice `(neumatico_id, fecha)` de `V11` sirve al lote de eventos.

## 4. Desvíos de convención

- `estadoActual` cruza `neumaticos.api` como `String`: el enum es interno de `neumaticos` y no amerita publicarlo.
- El "último envío" se toma del historial, no del neumático: el modelo no guarda tipo ni fecha del envío vigente.
- La lista de servicios repite el patrón de `StorageCenterList` en otra feature (una feature no importa otra).

## 5. Alternativas descartadas

- **`GET /neumaticos?servicio=&situacion=EN_REPARACION`** (como HU-40, sin backend): no trae tipo ni fecha del envío.
- **Endpoint en `trazabilidad` paginando eventos**: los eventos no saben si el neumático sigue en el servicio; exigiría consultar `neumaticos` por cada página y el total sería inexacto.
- **Guardar tipo y fecha en `neumaticos`** (migración): duplica el historial solo para esta vista.
