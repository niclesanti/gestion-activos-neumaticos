# Correcciones SCRUM-157 (centros homónimos, paginación, historial)

Sin commit, push, cambios en Jira, ni uso de los contenedores o volúmenes del compose. Sin migraciones nuevas: `V22__historial_neumaticos.sql` sigue siendo la última.

## Resumen

1. **Centro actual por identificador.** La ficha trae `ubicacion.centroAlmacenamientoPublicId` y `StoreTireDialog` compara por él. Cada tarjeta muestra el domicilio.
2. **Paginación en handler aparte** (cambio del humano a mitad de tarea). `GET /api/v1/centros-almacenamiento?page=0&size=10` (`params = "page"`, `hasRole('LECTOR')`, `Page<CentroAlmacenamientoOpcionDTO>` con domicilio, `PaginacionConfig`, orden `nombre, id`). El `GET` sin `page`, `tire-picker.tsx`, `use-storage-centers.ts` y `getStorageCenters` no cambiaron. El diálogo usa `useStorageCenterPages` (`["tires","storage-center-pages"]`). Domicilios por lote con `DomicilioApi.buscarDomicilios`.
3. **Historial.** `EventoNeumaticoDTO.centroAlmacenamiento`, mapeo de `EventoStock`, entrada `ENVIO_STOCK` en el mapa (ícono `Warehouse`, "Ingreso a stock", resumen y fila con el centro), i18n es/en.
4. **Specs y docs:** `specs/SCRUM-157/` (design, CA12 a CA14, T11 a T14), `specs/SCRUM-154/` (design, CA6, T15), `docs/estado-actual.md`, `docs/Seguridad/seguridad.md` 2.10.

## Decisiones

- **"Mostrar más" dentro del scroll,** al final de la lista: es donde se llega al recorrerla y los centros nuevos aparecen en el mismo lugar. Es el componente `features/tires/components/load-more.tsx`, ahora compartido con el historial; sus textos pasaron a `loadMore.*`.
- **Alto fijo** `h-[min(22rem,55svh)]` con tarjetas de `h-16`: 5 visibles. Con menos de 5 centros queda espacio libre; en pantallas de menos de 640 px de alto se ven menos de 5.
- **Centro actual en una página no cargada:** no se marca hasta que aparece; no puede elegirse sin estar visible.
- **Refresco del historial:** el riesgo es real por lectura de código (el listener es `@Async` y corre después del commit; no se reprodujo). Se arregló en `use-store-tire.ts`: si el historial estaba cargado, se vuelve a pedir a los 0,5, 2 y 5 s como máximo, hasta que sube el total de eventos. Si el listener tarda más o falla, el evento aparece recién en un refresco posterior.
- `prettier --write` sobre los archivos tocados; incluye `tire-history.tsx` y `tire-event-types.ts`, que el informe del merge marcaba sin formatear.

## Trazabilidad

- CA12: `UbicacionCentroProveedorTest`, `NeumaticoControllerTest` (ficha e ingreso), `DetalleNeumaticoIntegrationTests.enStock`, `RegistroCentroAlmacenamientoIntegrationTests.listaPaginadaConHomonimos`; UI en navegador.
- CA13: `CentroAlmacenamientoControllerTest` (`listaPaginada*`, `listarPaginadoSinToken`, `sinPageNoCambiaElListado`, `listaCentros`), `CentroAlmacenamientoServiceImplTest.listaCentrosPaginados`, `CentroAlmacenamientoMapperTest`, `DomicilioApiImplTest.buscarPorLote`; UI en navegador.
- CA14 (y CA6 de SCRUM-154): `EventoNeumaticoMapperTest.stock`, `HistorialNeumaticoServiceImplTest.eventoDeStock`, `HistorialNeumaticoControllerTest.listaConLector`, `HistorialNeumaticoIntegrationTests.ingresoAStock`; UI en navegador.

## Verificación

| Comando | Resultado |
|---|---|
| `npm run lint` | OK |
| `npm run typecheck` | OK |
| `VITE_API_URL=http://localhost:8080 npm run build` | OK (solo el aviso de chunk > 500 kB) |
| `mvn -B clean verify` (JDK 21.0.10, Maven 3.9.16) | BUILD SUCCESS, 938 tests, 0 fallos, 0 errores, cobertura JaCoCo cumplida |

No se corrió `./verify.sh` (suma `npm audit`) ni se probó en navegador.

## Pasos para el navegador

Requiere reconstruir backend y frontend. Usuario `victoria.editor` (seed), rutas `/settings`, `/tires`, `/transport-units`.

Preparación: en Configuración > Centros de almacenamiento, tener al menos 12 centros, dos con el mismo nombre y distinto domicilio. Recargar la página después de las altas (el alta no invalida las consultas de neumáticos).

1. `/tires`, ficha de un neumático "En espera" > "Ingresar a centro": 5 tarjetas visibles y scroll; los homónimos se distinguen por el domicilio; al final de la lista "Mostrar más" trae el resto y desaparece. En red: `?page=0&size=10` y `?page=1&size=10`.
2. Ingresar a uno de los homónimos. Reabrir el diálogo: solo ese queda deshabilitado con "Actual"; el otro se puede elegir y el traslado funciona sin 409.
3. Repetir con un centro actual de la segunda página: al abrir no hay "Actual"; tras "Mostrar más" aparece marcado.
4. Abrir la pestaña "Historial", y con ella activa ingresar o trasladar: en pocos segundos aparece "Ingreso a stock · <centro>" con "Último evento"; al desplegar, centro, registrado por y fecha. Revisar también en inglés.
5. "Mostrar más" del historial (neumático con más de 10 eventos) sigue funcionando.
6. Error de página siguiente: con la red cortada, "Mostrar más" deja los centros cargados y muestra el aviso con "Reintentar".
7. `/transport-units` > "Montar neumático" > "En stock": el select de centro lista todos, también los de más allá de los primeros 10 (request sin parámetros).
8. `victoria.lector`: en la ficha no ve "Ingresar a centro" y sí ve el evento en el historial.

## Observaciones

- El buscador del montaje sigue mostrando los homónimos solo por nombre y stock (se pidió no tocarlo).
- Hay dos handlers sobre el mismo método y path; OpenAPI admite una sola operación por ambos, así que Swagger puede mostrarlos combinados. No se revisó la salida de `/api-docs`.
- Sigue pendiente del merge: las bases locales que aplicaron la `V21__historial_neumaticos` vieja fallan la validación de Flyway, y la lista de migraciones de `CLAUDE.md` no menciona `V22`.

## Bloqueos

Ninguno.

## Prueba en el stack real (leader, 2026-12-07)

Volumen `postgres-data` recreado; Flyway aplicó `V21__eventos_stock` y `V22__historial_neumaticos`. Claude in Chrome, 12 centros (dos homónimos). OK: 5 tarjetas con scroll y "Mostrar más" (`?page=1&size=10`); homónimos por domicilio y solo el actual marcado; traslado entre homónimos sin 409; centro actual en la página 2; error de página siguiente y "Reintentar" (fallo simulado en el XHR); "Ingreso a stock · <centro>" en el historial (es/en), actualizado con la pestaña abierta; "Mostrar más" del historial; "Montar neumático" lista los 12 centros; Lector ve el evento y no ve la acción. Sin probar: vista móvil.

## Verificación (leader)

`./verify.sh`: [OK] (2026-12-07): `./mvnw -B verify`, lint, typecheck, build y `npm audit`. Era el único punto de `progress/review_correcciones_SCRUM-157.md`; el código no cambió después de la revisión.
