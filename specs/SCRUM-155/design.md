# Design — HU-36 SCRUM-155 enviar neumático a un servicio de reparación

Supone la rama rebasada sobre SCRUM-157 (pregunta abierta 1): reutiliza su bloqueo del neumático, la ficha con acciones y `V21`.

## 1. Contrato

**`PUT /api/v1/neumaticos/{publicId}/servicio-reparacion`** — `hasRole('EDITOR')`. Body `{ servicioPublicId: UUID, tipoReparacion: HOMBROS|RECAPADO|VULCANIZADO|OTROS, comentario?: String ≤ 512 }`. 200 `NeumaticoDetalleDTO` (la ficha de HU-14). Errores: 400 body inválido o tipo desconocido; 403 Lector; 404 neumático inexistente o con baja lógica, o servicio inexistente o dado de baja; 409 `NeumaticoNoDisponibleException`: `MONTADO` (mensaje "Primero desmontá el neumático…"), `EN_REPARACION` o `DE_BAJA`.

Orquesta `neumaticos` en una transacción:

1. Neumático con bloqueo `PESSIMISTIC_WRITE` (de SCRUM-157); 409 si no `estaDisponible()`, con el mensaje propio si está montado.
2. Nuevo puerto `neumaticos.api.EnvioServicioReparacion.registrarEnvio(servicioPublicId)`, implementado por `reparacion`: bloquea el servicio activo, `enviarNeumaticoReparacion()` (+1, firma `updated_*`) y devuelve id + nombre (DTO en `neumaticos.api`); 404 si no existe o tiene baja.
3. Si estaba `EN_STOCK`: `StockCentroAlmacenamiento.retirarNeumatico(centroId)` (existente).
4. Método de dominio en `Neumatico` (reemplaza al `enviarNeumaticoReparacion` actual, sin uso): `EN_REPARACION`, `enEspera=false`, servicio = destino, sin centro ni slot. No toca `estadoActual` ni recapados.
5. Publica `neumaticos.event.NeumaticoEnviadoAReparacion` (neumático id + serie, servicio id + nombre, tipo, comentario, usuario, fecha). `trazabilidad` lo graba como `EventoEnvioReparacion` (`tipo = ENVIO_REPARACION`) con un listener como `StockNeumaticoListener`.
6. Devuelve la ficha; la ubicación la resuelve `UbicacionServicioProveedor` (existente).

El enum `TipoReparacion` vive en `neumaticos.event` (cruza en el evento) y lo usa también el body.

**`GET /api/v1/servicios-reparacion`** (nuevo) — `hasRole('LECTOR')`. 200 lista completa de servicios activos ordenados por nombre: `{ publicId, nombre, cantidadNeumaticosEnReparacion }`.

**`GET /api/v1/servicios-reparacion?page=`** (nuevo) — mismo recurso paginado, con el criterio que quedó en develop para `GET /centros-almacenamiento?page=` (HU-39, commit `cd3e8a2`). **Cambio respecto de la versión anterior de este diseño ("servicios sin paginar")**: el selector del envío ya no usa la lista completa sino esta página, 10 por defecto y 20 máximo, orden fijo `nombre, id` (el `sort` se ignora), `Page<ServicioReparacionOpcionDTO>` con `{ publicId, nombre, cantidadNeumaticosEnReparacion, domicilio }` (el domicilio es opcional en un servicio: `null` si no tiene) y el domicilio resuelto por lote con `DomicilioApi.buscarDomicilios`. La lista sin `page` queda igual. `UbicacionOperativaDTO` suma `servicioReparacionPublicId` (como `centroAlmacenamientoPublicId`) y `deServicio(publicId, nombre)`. El diálogo del frontend comparte con el ingreso a centro el componente `PagedOptionList` (tarjetas con domicilio, "Mostrar más", estados de carga/vacío/error, opción actual deshabilitada por identificador) y `flattenPages`; los nombres de servicio son únicos (índice por nombre), pero igual se identifican por `publicId`.

**Frontend**: en `TireDetailDialog`, con `canPerform('tires.repair')` (admin/editor), botón "Enviar a reparación" junto a "Ingresar a centro". `EN_ESPERA`/`EN_STOCK` → abre `SendToRepairDialog`; `MONTADO` → deshabilitado, tooltip "Primero desmontá el neumático"; `EN_REPARACION` → deshabilitado, "Ya está en reparación".

`SendToRepairDialog` (`Dialog` + react-hook-form/zod): título con la serie y, si está en stock, "Sale de: «centro»". Campos (`Field`): servicio como tarjetas `RadioGroup` (nombre + `Badge` con su carga) en `ScrollArea`, `Empty` si no hay; tipo como chips (`RadioGroup` horizontal, ícono lucide por tipo); comentario `Textarea` opcional. Footer: Cancelar / "Enviar a reparación" con carga, deshabilitado sin servicio y tipo.

Éxito: guarda la ficha en `["tires","detail",publicId]`, invalida `["tires"]`, `notify.success`, cierra. 409 → refetch de la ficha, `notify.error` con el mensaje, cierra; 404 → `notify.error` y refetch de servicios.

Reutiliza `dialog`, `field`, `radio-group`, `textarea`, `badge`, `scroll-area`, `empty`, `tooltip`, `button`, `toast`. Nada que instalar.

## 2. Archivos

Backend (`.../gestion_neumaticos/`):

- `db/migration/V23__eventos_envio_reparacion.sql` — columnas y CHECK del evento.
- `neumaticos/domain/entity/Neumatico.java` — método de dominio del envío.
- `neumaticos/api/{EnvioServicioReparacion,ServicioReparacionDestinoDTO}.java` — puerto y DTO.
- `neumaticos/event/{NeumaticoEnviadoAReparacion,TipoReparacion}.java` — evento y enum.
- `neumaticos/domain/dto/EnvioReparacionRequestDTO.java` — body.
- `neumaticos/{service,controller}/**` — `enviarAReparacion` y endpoint `PUT`.
- `reparacion/service/EnvioServicioReparacionImpl.java` — implementación del puerto.
- `reparacion/repository/ServicioReparacionRepository.java` — búsqueda activa con bloqueo y listado activo por nombre.
- `reparacion/{controller,service,repository,mapper,domain/dto}/**` — `GET`, `GET ?page=`, `ServicioReparacionListadoDTO` y `ServicioReparacionOpcionDTO`; `UbicacionServicioProveedor` devuelve también el `publicId`.
- `trazabilidad/domain/entity/EventoEnvioReparacion.java`, `trazabilidad/listener/ReparacionNeumaticoListener.java` — registro del evento.

Frontend (`src/`):

- `lib/access.ts` — acción `tires.repair`.
- `features/tires/api/{repair-services-api,tires-api}.ts` — listado de servicios y request del envío.
- `features/tires/hooks/{use-repair-services,use-send-to-repair}.ts` — query y mutación.
- `features/tires/schemas/send-to-repair-schema.ts` — validación del diálogo.
- `features/tires/components/{tire-detail-dialog,send-to-repair-dialog}.tsx` — acción y diálogo.
- `lib/i18n/locales/{es,en}/tires.json` — `repair.*`.

Docs: `docs/Seguridad/seguridad.md` 2.10 (filas del `PUT` y del `GET`).

## 3. Migración

`V23__eventos_envio_reparacion.sql`: `trazabilidad.eventos_neumatico` + `servicio_reparacion_id BIGINT`, `nombre_servicio_reparacion VARCHAR(150)`, `tipo_reparacion VARCHAR(20)` (`CHECK` de valores); `CHECK`: `tipo = 'ENVIO_REPARACION'` ⇔ las tres no nulas (el reingreso lo ampliará). Sin GRANTs nuevos: ya existen los `UPDATE` del neumático (`V10`), del contador y `updated_*` del servicio (`V17`/`V19`) y del stock del centro (`V18`/`V19`); solo `gn_app` inserta eventos (`V11`).

## 4. Desvíos de convención

- Bloqueo `PESSIMISTIC_WRITE` del servicio (orden: neumático → servicio → centro): dos envíos concurrentes al mismo servicio no pierden un incremento.
- `PUT` sobre subrecurso singular con 200 y la ficha (no 204), como HU-39.
- El listado de servicios vive en `features/tires/api` porque una feature no importa otra (como los centros).

## 5. Alternativas descartadas

- **`POST /neumaticos/{id}/envios-reparacion` → 201**: rompe la simetría con HU-39 y no hay recurso "envío" consultable.
- **Orquestar desde `reparacion`**: la situación operativa es de `neumaticos`; obligaría a otra API inversa.
- **`Select` para el servicio**: las tarjetas muestran la carga de cada servicio.
