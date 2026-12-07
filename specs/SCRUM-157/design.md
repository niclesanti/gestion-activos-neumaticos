# Design — HU-39 SCRUM-157 ingresar neumático a centro de almacenamiento

## 1. Contrato

**`PUT /api/v1/neumaticos/{publicId}/centro-almacenamiento`** — `hasRole('EDITOR')`. Body `{ centroPublicId: UUID }` (`@NotNull`). 200 `NeumaticoDetalleDTO` actualizado (la misma ficha de HU-14). Errores: 400 body inválido; 403 Lector; 404 neumático inexistente o con baja lógica, o centro inexistente o dado de baja; 409 `NeumaticoNoDisponibleException` (existente) si está `MONTADO`, `EN_REPARACION`, con estado/situación `DE_BAJA` o ya en ese mismo centro.

Orquesta `neumaticos` (único escritor de la situación operativa), en una transacción:
1. Neumático con bloqueo `PESSIMISTIC_WRITE` (ver §4); valida situación `EN_ESPERA` o `EN_STOCK`.
2. Resuelve el id del destino por el puerto `StockCentroAlmacenamiento` (404); mismo centro → 409.
3. Nuevo método del puerto `ingresarNeumatico(destinoId, origenId?)`, implementado por `almacenamiento`: bloquea los centros en orden de id ascendente (sin deadlock en traslados cruzados), resta del origen si hay, suma al destino (firma `updated_*` por auditoría JPA) y devuelve id + nombre del destino (DTO nuevo en `neumaticos.api`).
4. Método de dominio en `Neumatico`: `EN_STOCK`, `enEspera=false`, centro = destino, sin slot ni servicio.
5. Publica `neumaticos.event.NeumaticoIngresadoAStock` (neumático id + serie, centro id + nombre, fecha, usuario); `trazabilidad` lo graba como `EventoStock` (`tipo = ENVIO_STOCK`) en un listener `@Async @TransactionalEventListener` con `ComoSistema`, como `MontajeNeumaticoListener`.
6. Devuelve la ficha (ubicación resuelta como en HU-14).

**Frontend**: en `TireDetailDialog`, con `canPerform('tires.store')` (admin/editor) y ficha cargada, botón "Ingresar a centro" en el footer junto a los "Próximamente". Si está `EN_ESPERA` o `EN_STOCK` (y no `DE_BAJA`) abre `StoreTireDialog`; si está `MONTADO` o `EN_REPARACION` queda deshabilitado con tooltip "Primero desmontalo / reingresalo de reparación" (mismo patrón de foco que `ComingSoonButton`).

`StoreTireDialog` (`Dialog`): título con la serie; si está en stock, línea "Hoy en: <centro>". Lista de centros como tarjetas seleccionables (`RadioGroup`, una tarjeta por centro con nombre, domicilio como dato secundario y badge con su stock; el centro actual deshabilitado con badge "Actual"); `Empty` si no hay centros. Footer: Cancelar / "Ingresar" (o "Trasladar" si está en stock), deshabilitado sin selección y con estado de carga.

**Centro actual por identificador** (corrección posterior): los nombres de centro pueden repetirse (la API lo permite), así que la ficha trae `ubicacion.centroAlmacenamientoPublicId` (`UbicacionOperativaDTO`) y el diálogo compara por él, nunca por nombre. Si el centro actual está en una página todavía no cargada, se marca cuando aparece.

**Listado paginado de centros** (corrección posterior): `GET /api/v1/centros-almacenamiento?page=0&size=10` — mismo path, handler aparte con `params = "page"`, `hasRole('LECTOR')`. 200 `Page<CentroAlmacenamientoOpcionDTO>` (`publicId`, `nombre`, `cantidadNeumaticosEnStock`, `domicilio`), `PaginacionConfig` (10 por defecto, máximo 20), orden fijo `nombre`, `id` (el `sort` se ignora). Los domicilios se leen por lote con `DomicilioApi.buscarDomicilios`. **Sin `page` el `GET` no cambia** (lista completa sin domicilio): lo sigue usando el buscador de "Montar neumático" (HU-31).

La lista tiene alto fijo para 5 tarjetas (`h-[min(22rem,55svh)]`, tarjetas `h-16`) y scroll. Con más páginas, "Mostrar más" al final de la lista, dentro del scroll (componente `LoadMore`, el mismo del historial): spinner mientras carga y aviso con reintento si falla una página siguiente.

Éxito: guarda la ficha devuelta en `["tires","detail",publicId]`, invalida `["tires"]` (listado y stock de centros), `notify.success`, cierra. Como el evento lo graba un listener `@Async` después del commit, si el historial ya estaba cargado se lo vuelve a pedir (a los 0,5, 2 y 5 s como máximo) hasta que aparezca el evento nuevo. 409 → refetch de la ficha, `notify.error` y cierra; 404 → `notify.error` y refetch de centros; 403/otros → error genérico. Lector: sin acción.

**Historial** (HU-33): el evento `ENVIO_STOCK` se ve en la pestaña "Historial" con ícono de depósito, etiqueta "Ingreso a stock" y el nombre del centro (`EventoNeumaticoDTO.centroAlmacenamiento`).

Reutiliza `dialog`, `radio-group`, `badge`, `scroll-area`, `empty`, `tooltip`, `button`, `alert`, `spinner`, `toast`. Nada que instalar. Centros con `useStorageCenterPages` (`useInfiniteQuery`, `["tires","storage-center-pages"]`).

## 2. Archivos

Backend (`.../gestion_neumaticos/`):
- `db/migration/V21__eventos_stock.sql` — columnas y CHECK del evento de stock.
- `neumaticos/domain/entity/Neumatico.java` — método de dominio de ingreso a stock.
- `neumaticos/repository/NeumaticoRepository.java` — búsqueda con bloqueo por `publicId`.
- `neumaticos/api/{StockCentroAlmacenamiento,CentroStockDTO}.java` — `ingresarNeumatico` y DTO de destino.
- `neumaticos/event/NeumaticoIngresadoAStock.java` — evento para trazabilidad.
- `neumaticos/domain/dto/IngresoCentroRequestDTO.java` — body.
- `neumaticos/{service,controller}/**` — `ingresarACentro` y endpoint `PUT`.
- `almacenamiento/service/StockCentroAlmacenamientoImpl.java` — movimiento de stock con bloqueo ordenado.
- `neumaticos/api/UbicacionOperativaDTO.java`, `almacenamiento/service/UbicacionCentroProveedor.java` — `publicId` del centro actual.
- `almacenamiento/{controller,service,repository,mapper}/**`, `almacenamiento/domain/dto/CentroAlmacenamientoOpcionDTO.java`, `common/{api,service,repository}/Domicilio*` — listado paginado con domicilio.
- `trazabilidad/{domain/dto,mapper}/EventoNeumatico*` — el evento de stock en el historial.
- `trazabilidad/domain/entity/EventoStock.java`, `trazabilidad/listener/StockNeumaticoListener.java` — registro del evento.

Frontend (`src/`):
- `lib/access.ts` — acción `tires.store`.
- `features/tires/api/tires-api.ts`, `hooks/use-store-tire.ts` — request y mutación.
- `features/tires/components/{tire-detail-dialog,store-tire-dialog}.tsx` — acción y diálogo.
- `features/tires/api/storage-centers-api.ts`, `hooks/{use-storage-center-pages,use-tire-history}.ts`, `components/{load-more,tire-history}.tsx`, `lib/tire-event-types.ts`, `lib/address.ts` (`formatAddress`).
- `lib/i18n/locales/{es,en}/tires.json` — `store.*`.

Docs: `docs/Seguridad/seguridad.md` 2.10 (filas del `PUT`, del `GET` paginado de centros y del historial).

## 3. Migración

`V21__eventos_stock.sql`: `trazabilidad.eventos_neumatico` + `centro_almacenamiento_id BIGINT` y `nombre_centro_almacenamiento` (mismo largo que el nombre del centro); `CHECK`: `tipo = 'ENVIO_STOCK'` ⇔ ambas no nulas (los demás tipos, nulas). Sin GRANTs nuevos: `V10` ya da `UPDATE` de `situacion_operativa_vigente`, `en_espera`, `centro_almacenamiento_id`; `V18`/`V19` el de `cantidad_neumaticos_en_stock` y `updated_*` del centro; solo `gn_app` inserta eventos (`V11`). El Lector sigue sin `UPDATE`.

## 4. Desvíos de convención

- Bloqueo `PESSIMISTIC_WRITE` del neumático: dos ingresos simultáneos del mismo neumático a centros distintos sumarían stock dos veces (no hay índice único que lo frene). Riesgo conocido: `montar` (HU-31) no bloquea el neumático; un montaje concurrente con un ingreso podría pasar ambas validaciones. Se deja anotado, fuera de alcance.
- `PUT` sobre un subrecurso singular devuelve 200 con la ficha (no 204): el frontend refresca con la respuesta, como HU-31/32.

## 5. Alternativas descartadas

- **`PUT /centros-almacenamiento/{id}/neumaticos/{neumaticoId}` orquestado por `almacenamiento`**: el estado operativo es de `neumaticos`; obligaría a otra API inversa y no podría devolver la ficha.
- **Dos eventos en el traslado (egreso + ingreso)**: CA3 pide un evento de stock; el egreso es otra HU.
- **Paginar el `GET` de centros existente**: rompería el buscador del montaje (HU-31); por pedido humano la paginación va en un handler aparte. Un subpath propio (`/paginados` o similar) se descartó por la convención REST (paginación en query params).
- **Deducir el centro actual por nombre**: con homónimos no marcaba ninguno y terminaba en 409.
- **Disparar desde la página Almacenamiento**: es placeholder; la ficha ya muestra la ubicación (pregunta abierta 5).
