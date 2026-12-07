# impl SCRUM-154 (HU-33) — historial de trazabilidad de un neumático

## Resumen

Jira: tarjeta en "En progreso", Start date 2026-12-06.

Backend
- `V21__historial_neumaticos.sql`: `SELECT` + política permisiva sobre `trazabilidad.eventos_neumatico` para los tres roles; función `SECURITY DEFINER` `usuarios.resolver_auditores(uuid[])` (solo `public_id`, `nombre_usuario`, `nombre_apellido`; `EXECUTE` a los tres roles).
- `GET /api/v1/neumaticos/{publicId}/eventos` (`HistorialNeumaticoController`, `hasRole('LECTOR')`), página 10 por defecto / 20 máximo, orden fijo `fecha desc, id desc` (el `sort` del cliente se ignora). 404 si el neumático no existe o tiene baja lógica (`NeumaticoApi.buscarIdActivoPorPublicId`).
- `EventoNeumaticoDTO` plano + `EventoNeumaticoMapper` (MapStruct, un método por subtipo: compra, asignación, desasignación; subtipo desconocido mapea los datos comunes). Firmantes resueltos una vez por página con `AuditoresResolver`.
- `AuditoresResolverImpl` pasa a usar la función (`UsuarioRepository.resolverAuditores` + proyección `AuditorResuelto`); se retiró `findAllByPublicIdIn`.
- Docs: `docs/Seguridad/seguridad.md` (tabla 2.10, trazabilidad y función en 2.11).

Frontend
- Instalados con la CLI `trace` y `spinner` (`collapsible` no se tocó; se corrigió el import de `cn` a `@/lib/utils`).
- `TireDetailDialog`: pestañas "Ficha" | "Historial"; se quitó el botón "Ver historial" ("Ver ubicación" sigue). `TireHistory` con `useInfiniteQuery` (`["tires","history",publicId]`), `Trace`/`TraceCollapsible` por evento, `Skeleton`, `Empty`, error de primera página con Reintentar, error de página siguiente con `Alert` inline + Reintentar, botón "Mostrar más" (`Button` + `Spinner`).
- Mapa único `features/tires/lib/tire-event-types.ts` (tipo -> ícono, etiqueta, resumen, filas) con fallback genérico.
- i18n es/en (`detail.tabs.*`, `history.*`).

- Ajustes del humano: `Badge` "Último evento" solo en el evento más reciente (no se repite al cargar más), subtítulo de la ficha actualizado (es/en) y comentario de `TireEventRow` reubicado.

CA5 y CA6 diferidos (decisión del humano); el historial queda preparado para sumar tipos.

## Trazabilidad

- CA1 -> `HistorialNeumaticoControllerTest` (lista, 10 por defecto, máx. 20, sort ignorado, 404, 400, 401, roles), `HistorialNeumaticoServiceImplTest.ordenFijo`, `HistorialNeumaticoIntegrationTests` (orden, desempate por id, paginación, otros neumáticos excluidos, 404 por baja lógica, cada rol), `AutorizacionBaseDatosTests` (`trazabilidad.eventos_neumatico`: los tres roles leen y no escriben); UI: pestaña Historial (navegador).
- CA2 -> `EventoNeumaticoMapperTest.compra`, `HistorialNeumaticoIntegrationTests.datosPorTipoYDesempate`; UI: navegador.
- CA3 -> `EventoNeumaticoMapperTest.asignacion` / `asignacionSinConductor`, integración `datosPorTipoYDesempate`; UI: navegador.
- CA4 -> `EventoNeumaticoMapperTest.desasignacion`, integración `datosPorTipoYDesempate`; UI: navegador.
- CA7 -> `EventoNeumaticoMapperTest.compra` / `firmanteDesconocido` / `usuarioNoUuid`, `HistorialNeumaticoIntegrationTests.listaOrdenadaConFirmante` (Editor/Lector resuelven el firmante) y `firmanteEliminado`, `AutorizacionBaseDatosTests.ResolverAuditores`, `AuditoresResolverImplTest`; UI: "Registrado por" y fecha/hora en el detalle (navegador).
- CA5, CA6 -> diferidos.

## Pasos para el navegador

Stack en `http://localhost:3000`; usuarios de seed `victoria.administrador` / `victoria.editor` / `victoria.lector` (`Admin.1234` / `Editor.1234` / `Lector.1234`).
1. Ruta `/tires`. Preparar eventos: como editor, registrar un neumático NUEVO con proveedor (genera la compra) y montarlo en una posición de una unidad (con y sin conductor) y luego reemplazarlo/desmontarlo (HU-31) para tener asignación y desasignación. Los eventos se registran de forma asíncrona (esperar un instante).
2. Abrir la ficha del neumático: aparecen las pestañas "Ficha" (abre por defecto) e "Historial"; el footer solo tiene "Ver ubicación" deshabilitado.
3. Pestaña "Historial" (CA1): skeleton al cargar y luego eventos del más reciente al más antiguo, cada uno con ícono, etiqueta + resumen y fecha corta. Con más de 10 eventos aparece "Mostrar más" (ancho completo); al pulsarlo se deshabilita con spinner y "Cargando…" y se suman los siguientes sin perder los ya cargados; desaparece en la última página.
3b. Solo el primer evento (el más reciente) muestra el badge "Último evento"; tras "Mostrar más" los nuevos no lo tienen. El subtítulo de la ficha dice "Datos técnicos, trazabilidad, ubicación y situación operativa actual del neumático."
4. Desplegar cada evento: compra muestra Proveedor (CA2); asignación muestra Unidad, Posición y Conductor solo si lo hubo (CA3); desasignación Unidad y Posición (CA4). Todos muestran "Registrado por" (nombre y apellido) y fecha y hora completas (CA7), y el comentario si existe.
5. Neumático sin eventos: estado vacío. Cambiar a EN y volver: textos en inglés.
6. Repetir como `victoria.lector` y `victoria.editor`: la pestaña Historial funciona con los tres roles y el nombre de quien registró se ve (no "Usuario desconocido"). No hay acción de escritura en esta HU, por lo que ningún rol debe quedar sin ver el historial.
7. Consola sin errores; en red, `GET /api/v1/neumaticos/{publicId}/eventos?page=0&size=10` (y `page=1` al pedir más) con 200.

## Bloqueos

Ninguno.

## Verificación final

`./verify.sh --all` verde: backend `mvnw verify` (tests + JaCoCo), frontend lint, typecheck, build y `npm audit`.

verify.sh: [OK] (leader, 2026-12-06)

## Prueba en el stack real

Leader, 2026-12-06, `docker compose up -d --build`, Chrome (desktop 1366 px). Resultado: **OK, sin defectos.**
- Ficha con pestañas "Ficha" (por defecto) | "Historial"; footer solo "Ver ubicación" deshabilitado.
- Historial (editor) de `AB-MW6M8G3E-1`: eventos de más reciente a más antiguo con ícono, etiqueta + resumen y fecha corta. `GET .../eventos?page=0&size=10` 200.
- Paginación: con 13 eventos (9 insertados a mano en la BD local con comentario `prueba-scrum-154`, borrados al terminar) se ven 10 + "Mostrar más"; al pulsarlo `page=1&size=10` 200, se suman los 3 restantes sin perder los anteriores y el botón desaparece.
- Detalle: asignación con Unidad, Posición, Conductor, Registrado por, Fecha y hora (CA3); compra con Proveedor, Comentario, Registrado por, Fecha y hora (CA7, CA2).
- Lector: `CD MW6M8M6P/2` sin eventos muestra el estado vacío; en `AB-MW6M8G3E-1` ve "Registrado por: Santiago" (otro usuario), o sea la función `resolver_auditores` funciona para lector.
- EN: pestañas "Details | History", "Mounting/Unmounting", "Recorded by", fecha en formato en-US.
- Consola sin errores.
- Observación (no defecto): el eje vertical de `Trace` solo se dibuja en el contenido desplegado de cada evento, no une los íconos entre eventos (es el diseño del componente).
- No probado: vista mobile, estado de error de red.

### Ajustes tras la revisión humana (badge, subtítulo)

- verify.sh: [OK] (leader, 2026-12-06; requirió `mvnw clean` porque `target/` tenía clases compiladas con Java 25 por el IDE).
- Navegador (editor, `AB-MW6M8G3E-1`): subtítulo "Datos técnicos, trazabilidad, ubicación y situación operativa actual del neumático."; badge "Último evento" solo en el evento más reciente. OK.
