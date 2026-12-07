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

`StoreTireDialog` (`Dialog`): título con la serie; si está en stock, línea "Hoy en: <centro>". Lista de centros como tarjetas seleccionables (`RadioGroup`, una tarjeta por centro con nombre y badge con su stock; el centro actual deshabilitado con badge "Actual"), dentro de `ScrollArea` si son muchos; `Empty` si no hay centros. Footer: Cancelar / "Ingresar" (o "Trasladar" si está en stock), deshabilitado sin selección y con estado de carga. Centros con `useStorageCenters` (ya existe, bajo `["tires"]`).

Éxito: guarda la ficha devuelta en `["tires","detail",publicId]`, invalida `["tires"]` (listado y stock de centros), `notify.success`, cierra. 409 → refetch de la ficha, `notify.error` y cierra; 404 → `notify.error` y refetch de centros; 403/otros → error genérico. Lector: sin acción.

Reutiliza `dialog`, `radio-group`, `badge`, `scroll-area`, `empty`, `tooltip`, `button`, `toast`. Nada que instalar.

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
- `trazabilidad/domain/entity/EventoStock.java`, `trazabilidad/listener/StockNeumaticoListener.java` — registro del evento.

Frontend (`src/`):
- `lib/access.ts` — acción `tires.store`.
- `features/tires/api/tires-api.ts`, `hooks/use-store-tire.ts` — request y mutación.
- `features/tires/components/{tire-detail-dialog,store-tire-dialog}.tsx` — acción y diálogo.
- `lib/i18n/locales/{es,en}/tires.json` — `store.*`.

Docs: `docs/Seguridad/seguridad.md` 2.10 (fila del `PUT`).

## 3. Migración

`V21__eventos_stock.sql`: `trazabilidad.eventos_neumatico` + `centro_almacenamiento_id BIGINT` y `nombre_centro_almacenamiento` (mismo largo que el nombre del centro); `CHECK`: `tipo = 'ENVIO_STOCK'` ⇔ ambas no nulas (los demás tipos, nulas). Sin GRANTs nuevos: `V10` ya da `UPDATE` de `situacion_operativa_vigente`, `en_espera`, `centro_almacenamiento_id`; `V18`/`V19` el de `cantidad_neumaticos_en_stock` y `updated_*` del centro; solo `gn_app` inserta eventos (`V11`). El Lector sigue sin `UPDATE`.

## 4. Desvíos de convención

- Bloqueo `PESSIMISTIC_WRITE` del neumático: dos ingresos simultáneos del mismo neumático a centros distintos sumarían stock dos veces (no hay índice único que lo frene). Riesgo conocido: `montar` (HU-31) no bloquea el neumático; un montaje concurrente con un ingreso podría pasar ambas validaciones. Se deja anotado, fuera de alcance.
- `PUT` sobre un subrecurso singular devuelve 200 con la ficha (no 204): el frontend refresca con la respuesta, como HU-31/32.

## 5. Alternativas descartadas

- **`PUT /centros-almacenamiento/{id}/neumaticos/{neumaticoId}` orquestado por `almacenamiento`**: el estado operativo es de `neumaticos`; obligaría a otra API inversa y no podría devolver la ficha.
- **Dos eventos en el traslado (egreso + ingreso)**: CA3 pide un evento de stock; el egreso es otra HU.
- **Disparar desde la página Almacenamiento**: es placeholder; la ficha ya muestra la ubicación (pregunta abierta 5).
