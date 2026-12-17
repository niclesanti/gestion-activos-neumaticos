# Implementación SCRUM-155 — HU-36 Enviar un neumático a un servicio de reparación

## Resumen

Jira: tarjeta en "En progreso" y Start date 2026-12-07.

Backend
- `V23__eventos_envio_reparacion.sql` (V22 ya era `historial_neumaticos`): `servicio_reparacion_id`, `nombre_servicio_reparacion` y `tipo_reparacion` en `trazabilidad.eventos_neumatico`, con `CHECK` de la lista (`HOMBROS|RECAPADO|VULCANIZADO|OTROS`) y `CHECK` `tipo = 'ENVIO_REPARACION'` <=> las tres columnas no nulas. Sin GRANTs nuevos.
- `PUT /api/v1/neumaticos/{publicId}/servicio-reparacion` (`hasRole('EDITOR')`), body `{servicioPublicId, tipoReparacion, comentario?}`, 200 con `NeumaticoDetalleDTO`. `NeumaticoServiceImpl.enviarAReparacion`: bloquea el neumático (`PESSIMISTIC_WRITE`), 409 con mensaje "Primero desmontá…" si está `MONTADO`, 409 genérico si `EN_REPARACION`/`DE_BAJA` (situación o estado), registra el envío en el servicio por el puerto, descuenta del centro solo si estaba `EN_STOCK`, aplica `Neumatico.enviarAReparacion` (sin tocar estado técnico ni recapados) y publica `NeumaticoEnviadoAReparacion`. Orden de bloqueos: neumático, servicio, centro. El comentario se normaliza (vacío = null).
- Puerto `neumaticos.api.EnvioServicioReparacion.registrarEnvio` (+ `ServicioReparacionDestinoDTO`) implementado por `reparacion.service.EnvioServicioReparacionImpl`: bloquea el servicio activo (`findActivoParaActualizarByPublicId`), `enviarNeumaticoReparacion()`, 404 si no existe o tiene baja.
- `neumaticos.event.{NeumaticoEnviadoAReparacion,TipoReparacion}`; `Neumatico.enviarNeumaticoReparacion(Long)` (sin uso) reemplazado por `enviarAReparacion`.
- `GET /api/v1/servicios-reparacion` (`hasRole('LECTOR')`): activos por nombre, `{publicId, nombre, cantidadNeumaticosEnReparacion}` (`ServicioReparacionListadoDTO`), lista completa; no cambia.
- `GET /api/v1/servicios-reparacion?page=` (`hasRole('LECTOR')`), igual que `GET /centros-almacenamiento?page=` de develop (`cd3e8a2`): `Page<ServicioReparacionOpcionDTO>` `{publicId, nombre, cantidadNeumaticosEnReparacion, domicilio}` (domicilio `null` si el servicio no lo tiene), 10 por defecto y 20 máximo, orden fijo `nombre, id` (el `sort` se ignora), domicilios por lote con `DomicilioApi.buscarDomicilios`. Es el que usa el diálogo.
- `UbicacionOperativaDTO` suma `servicioReparacionPublicId` y `deServicio(publicId, nombre)` (como `centroAlmacenamientoPublicId`/`deCentro`); `UbicacionServicioProveedor` lo completa.
- Trazabilidad: `EventoEnvioReparacion` (`ENVIO_REPARACION`) y `ReparacionNeumaticoListener` (`@Async @TransactionalEventListener`, `ComoSistema`).
- `docs/Seguridad/seguridad.md` 2.10: filas del `PUT` y del `GET`.

Frontend
- `lib/access.ts`: acción `tires.repair` (admin/editor).
- `features/tires`: `api/repair-services-api.ts` (`getRepairServicesPage`, `RepairServiceChoice` con domicilio), `sendTireToRepair` y `servicioReparacionPublicId` en `tires-api.ts`, `hooks/{use-repair-service-pages,use-send-to-repair}.ts` (`useInfiniteQuery` bajo `["tires"]`, como `use-storage-center-pages`), `schemas/send-to-repair-schema.ts`, `components/send-to-repair-dialog.tsx` (servicio como tarjetas con domicilio, badge de carga y "Mostrar más"; tipo como chips con ícono, comentario opcional; 409 refresca la ficha y cierra, 404 refresca servicios), y `RepairAction` en `tire-detail-dialog.tsx` (habilitada en espera/stock; deshabilitada con tooltip si está montado o en reparación; oculta si está de baja o sin permiso). i18n es/en (`repair.*`, `detail.actions.repair*`). Nada que instalar.

### Adaptaciones al código actual (develop con HU-33, HU-39 y correcciones)
- Migración `V23` (no `V22`). Spec (`tasks.md`/`design.md`) corregido a `V23` y tasks marcadas.
- El historial (HU-33) ya está en develop y la regla de `CLAUDE.md` pide integrar cada tipo nuevo en el mismo cambio: el evento `ENVIO_REPARACION` se ve en la pestaña "Historial" (ícono llave, "Envío a reparación", servicio y tipo; el comentario ya sale por la fila genérica). Para eso: `EventoNeumaticoDTO` suma `servicioReparacion` y `tipoReparacion`, `EventoNeumaticoMapper` su `@SubclassMapping`, `TireEvent` los campos, `tire-event-types.ts` la entrada (`TireEventRow` gana `valueKey` para valores traducidos) y `history.*` es/en; también se actualizó el texto de `history.empty.description`. No estaba en el spec: es consecuencia directa del patrón vigente, sin decisión de producto.
- Refresco del historial tras el envío (el evento lo graba un listener `@Async`): `countEvents`/`waitForNewEvent` salieron de `use-store-tire.ts` a `use-tire-history.ts` (`countHistoryEvents`/`waitForNewHistoryEvent`) y los usan `use-store-tire` y `use-send-to-repair`; el comportamiento de HU-39 no cambió.
- Servicio para elegir: sigue la lógica de "Ingresar a centro" tal como quedó en develop (`cd3e8a2`), no la anterior de SCRUM-157. El listado va paginado (`?page=`) con domicilio en cada tarjeta, "Mostrar más", estados de carga/vacío/error y la ubicación expone el identificador del servicio. Lo común se extrajo y lo usan los dos diálogos: `components/paged-option-list.tsx` (`PagedOptionList`: skeleton, error con reintento, vacío, tarjetas con domicilio, opción actual deshabilitada por `publicId`, `LoadMore`) y `lib/flatten-pages.ts` (`flattenPages`, sin repetidos). `store-tire-dialog.tsx` pasó a usarlos sin cambiar su comportamiento. Como el envío solo parte de espera/stock (en reparación está bloqueado), no hay "servicio actual" para deshabilitar en este diálogo; el identificador queda en la ubicación para la ficha. Los nombres de servicio son únicos en la base, pero igual se distinguen por `publicId`.
- El botón "Enviar a reparación" va como `outline` para dejar "Ingresar a centro" como única acción primaria del footer.

## Trazabilidad

- CA5 → `EnvioReparacionIntegrationTests.enviaDesdeEspera`, `NeumaticoServiceImplTest.EnviarAReparacion.enEspera`, `NeumaticoControllerTest.EnviarAReparacion.envia` (REST Docs `neumatico-enviar-reparacion`), `NeumaticoTest.enviaAReparacion`, `EnvioServicioReparacionImplTest.sumaUnNeumatico`
- CA6 → `EnvioReparacionIntegrationTests.enviaDesdeStock`, `NeumaticoServiceImplTest.EnviarAReparacion.enStock`
- CA7 → `EnvioReparacionIntegrationTests.enviaDesdeEspera` (evento con servicio, tipo, comentario, usuario), `ReparacionNeumaticoListenerTest.guardaElEnvio`, `EventoNeumaticoMapperTest.envioReparacion`, `HistorialNeumaticoServiceImplTest.eventoDeEnvioAReparacion`, `HistorialNeumaticoIntegrationTests.envioAReparacion` (3 roles), `HistorialNeumaticoControllerTest.listaConLector`
- CA8 → `NeumaticoControllerTest.EnviarAReparacion.cuerpoInvalido` (sin servicio, sin tipo, tipo desconocido, UUID inválido) y `comentarioLargo`; `EnvioReparacionIntegrationTests.restriccionDelEvento` (CHECK de V23)
- CA9 → `NeumaticoTest.enviaAReparacion`, `NeumaticoServiceImplTest.EnviarAReparacion.enEspera`, `EnvioReparacionIntegrationTests.enviaDesdeEspera` (estado y recapados intactos)
- CA10 → `NeumaticoServiceImplTest.EnviarAReparacion.montado`, `EnvioReparacionIntegrationTests.rechazados`, `NeumaticoControllerTest.EnviarAReparacion.montado` (409)
- CA11 → `NeumaticoServiceImplTest.EnviarAReparacion.noDisponible` / `estadoDeBaja`, `EnvioReparacionIntegrationTests.rechazados`
- CA12 (backend) → `NeumaticoControllerTest.EnviarAReparacion.lectorNoEnvia` (403), `EnvioReparacionIntegrationTests.lectorNoEnvia` (la base niega el `UPDATE`)
- CA12 (UI) → lint + typecheck + build + navegador: el Lector no ve "Enviar a reparación"
- CA13 → (frontend) lint + typecheck + build + navegador; backend de apoyo: `ServicioReparacionControllerTest.lista` (GET para los tres roles, REST Docs `servicio-reparacion-listar`), `ServicioReparacionControllerTest.sinPageNoCambiaElListado`, `listaPaginada` (REST Docs `servicios-reparacion-listar-paginado`), `listaPaginadaCualquierNivel`, `listaPaginadaSinDomicilio`, `listaPaginadaTamanioMaximo`, `listarPaginadoSinToken`; `ServicioReparacionServiceImplTest.listaLosActivos`, `listaServiciosPaginados` (orden fijo, domicilio por lote), `listaServiciosPaginadosSinDomicilio`; `ServicioReparacionMapperTest.toListadoDTO...`, `toOpcionDTOCopiaNombreCargaYDomicilio`; `RegistroServicioReparacionIntegrationTests.listaPaginada` (páginas sin repetir ni saltear, con y sin domicilio, para el lector)
- Ubicación con identificador del servicio → `UbicacionServicioProveedorTest.devuelveNombreEIdentificadorDelServicio`, `DetalleNeumaticoIntegrationTests.enReparacion`, `NeumaticoServiceImplTest` (detalle y envío), `NeumaticoControllerTest.EnviarAReparacion.envia` (`ubicacion.servicioReparacionPublicId`, REST Docs)
- CA14 → (frontend) lint + typecheck + build + navegador: montado muestra la acción deshabilitada con tooltip
- Servicio dado de baja → 404 y no se lista: `EnvioReparacionIntegrationTests.noEncontrados`, `EnvioServicioReparacionImplTest.servicioInexistente`, `NeumaticoServiceImplTest.EnviarAReparacion.servicioInexistente`
- Concurrencia → `EnvioReparacionIntegrationTests.enviosSimultaneos` (dos neumáticos al mismo servicio suman 2)
- Migración/RLS/módulos → `AutorizacionBaseDatosTests` y `ModularityTests` verdes.

Ajuste a la lógica de develop (paginado): corridos `ServicioReparacion*Test, UbicacionServicioProveedorTest, NeumaticoServiceImplTest, NeumaticoControllerTest, NeumaticoMapperTest, CentroAlmacenamiento*Test, UbicacionCentroProveedorTest` (226 OK) y `DetalleNeumaticoIntegrationTests, RegistroServicioReparacionIntegrationTests, EnvioReparacionIntegrationTests, ModularityTests, HistorialNeumatico*, DomicilioApiImplTest` verdes; frontend `npm run lint`, `typecheck` y `VITE_API_URL=http://localhost:8080 npm run build` sin errores. Corridas anteriores (JDK 21 + `mvn`): `NeumaticoTest, NeumaticoServiceImplTest, NeumaticoControllerTest, EnvioServicioReparacionImplTest, ReparacionNeumaticoListenerTest, EventoNeumaticoMapperTest, HistorialNeumaticoServiceImplTest, ServicioReparacionMapperTest, ServicioReparacionServiceImplTest, ServicioReparacionControllerTest` (158 OK, el único error era el REST Docs del historial, ya corregido); luego `HistorialNeumaticoControllerTest, EnvioReparacionIntegrationTests, HistorialNeumaticoIntegrationTests, IngresoCentroAlmacenamientoIntegrationTests, ModularityTests, AutorizacionBaseDatosTests, RegistroServicioReparacionIntegrationTests` (118 OK). Frontend: `npm run lint`, `npm run typecheck` y `VITE_API_URL=http://localhost:8080 npm run build` sin errores. `./verify.sh` no se corrió (lo hace el leader).

## Pasos para el navegador

Usuarios de seed: `victoria.administrador` (`Admin.1234`), `victoria.editor` (`Editor.1234`), `victoria.lector` (`Lector.1234`). Ruta: `http://localhost:3000/tires`, abrir la ficha (clic en la fila). Hace falta al menos un servicio de reparación (Configuración > Servicios de reparación) y neumáticos en espera, en stock y montado. Si la base local ya aplicó una `V21__historial_neumaticos` vieja, recrear el volumen (`docker compose down -v`).

1. Editor/administrador, neumático "En espera" (CA13): el footer muestra "Ingresar a centro" y "Enviar a reparación". El diálogo lista los servicios como tarjetas con nombre, domicilio (si lo tienen; truncado con tooltip) y su carga ("N en reparación"); con más de 10 servicios aparece "Mostrar más" al pie de la lista y agrega la página siguiente sin repetir; si esa carga falla, aviso con reintento y lo ya cargado se conserva; "Enviar a reparación" está deshabilitado hasta elegir servicio y tipo (Hombros, Recapado, Vulcanizado, Otros). Cancelar cierra sin cambios. Elegir servicio y tipo, comentario opcional y confirmar: toast de éxito, la ficha pasa a "En reparación" con ese servicio como ubicación, el estado técnico no cambia y en la pestaña "Historial" aparece "Envío a reparación · <servicio>" con tipo y comentario (puede tardar un par de segundos).
2. Neumático "En stock": el diálogo dice "Sale de: <centro>". Tras enviar, el stock del centro baja 1 (filtro por centro del listado o Configuración > Centros) y la carga del servicio sube 1 (se ve al reabrir el diálogo con otro neumático).
3. Neumático "Montado" (CA14): "Enviar a reparación" aparece deshabilitado; hover o foco muestra "Primero desmontá el neumático".
4. Neumático "En reparación": acción deshabilitada, tooltip "Ya está en reparación". Neumático "De baja": no aparece.
5. Lector (CA12): en la ficha de cualquier neumático no aparece "Enviar a reparación" (ni "Ingresar a centro").
6. Sin servicios registrados: el diálogo muestra el estado vacío con la indicación de registrar uno en Configuración. Con el backend caído (o devolviendo error) muestra "No se pudieron cargar los servicios" con "Reintentar"; mientras carga, tres tarjetas de esqueleto.
7. Regresión de "Ingresar a centro" (mismo componente de lista): el diálogo se ve y se comporta igual que antes (tarjetas con domicilio, "Actual" en el centro donde ya está, "Mostrar más", vacío y error).
8. Dos servicios con domicilios distintos (nombres distintos) se distinguen por la línea de domicilio; un servicio sin domicilio muestra solo el nombre.

## Bloqueos

Ninguno.

Notas para el leader
- `NeumaticoApiImpl.montar` (HU-31) sigue sin bloquear el neumático: un montaje concurrente con un envío podría pasar ambas validaciones (riesgo ya anotado en HU-39, fuera de alcance).
- Pendientes de docs que tocan al leader: `CLAUDE.md` (lista de acciones de `ACTION_ACCESS` suma `tires.repair`; migraciones hasta `V23__eventos_envio_reparacion`; el `GET /servicios-reparacion`) y `docs/estado-actual.md`.
- `prettier --check` marca varios archivos tocados (`tire-detail-dialog`, `tires-api`, `tire-event-types`, `tire-history`, `access.ts`), que ya venían marcados o tienen CRLF; solo se formateó el archivo nuevo `send-to-repair-dialog.tsx`. CI no corre ese chequeo.
- Las rutas largas de `src/test` superan los 260 caracteres de Windows: scripts con Python sin prefijo `\\?\` no las abren (las herramientas del agente sí).

## Verificación (leader)
- verify.sh --frontend: [OK] (npm ci, lint, typecheck, build, audit). Backend: `mvn -B verify` con JDK 21 (./mvnw no descarga Maven en esta máquina): 984 tests, 0 fallas, cobertura >= 85 %, BUILD SUCCESS. Prueba en navegador: pendiente (la hace el humano).
