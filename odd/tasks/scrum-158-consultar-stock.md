# SCRUM-158 (HU-40) — Consultar el stock de un centro de almacenamiento

Feature branch `feature/consultar-stock`. Solo visualización: la actualización del stock la hacen otras historias.
Backend sin cambios: `GET /api/v1/centros-almacenamiento?page=` y `GET /api/v1/neumaticos?centro=&situacion=EN_STOCK` ya existen (`hasRole('LECTOR')`).

## Specs

- S1 (historia): "Como usuario del sistema (cualquier nivel de acceso), quiero consultar el stock actualizado de neumáticos disponibles en cada centro de almacenamiento, para conocer en todo momento cuántas unidades hay disponibles y evitar compras anticipadas innecesarias o faltantes de stock."
- S2 (criterio 1): "Dado que un usuario accede a la ficha de un centro de almacenamiento, cuando la pantalla carga, entonces el sistema debe mostrar la cantidad total de neumáticos en stock y su detalle individual (número de serie, marca, estado) de forma paginada."
- S3 (criterio 2): "Dado que se realiza cualquier operación que afecte el stock de un centro (ingreso, asignación a una unidad, envío a reparación), cuando la operación se confirma, entonces el conteo de stock del centro debe reflejar el cambio de forma inmediata, sin requerir una actualización manual o recarga diferida." — solo la visualización: las consultas cuelgan de `["tires"]`, que invalidan las mutaciones existentes.
- S4 (usuario): "En la pagina de storage-page.tsx visualizar el stock de cada centro de almacenamiento."
- S5 (usuario): "Algo útil podría ser que se pueda acceder al detalle de cada neumático dentro del stock. Para ello se podría reutilizar tire-detail-dialog.tsx"

## Tasks

- T1 [S1-S5] inline — Página `/storage`: centros paginados con su stock, stock del centro elegido paginado (serie, marca, estado), ficha del neumático inyectada desde `router.tsx` (`lib/tire-detail.ts`), `/storage` abierta al lector, i18n es/en, docs (`seguridad.md`, AGENTS.md). Risk: item 2 (autorización de interfaz). Commit: ver git log (feat: Consulta del stock por centro de almacenamiento.)
- T2 [S1-S5] gentle-ai-verify — Verificación independiente (item 2) + `./verify.sh --frontend`. Resultado: verify.sh --frontend verde; gentle-ai-verify S1-S5 met, sin bloqueantes. Pendiente: chequeo en navegador (humano).

## Log

- L1 (pedido original): "vamos a implementar la historia de usuario SCRUM-158 de jira. trabaja con ODD. Omitir la parte de actualizar stock porque eso lo hacen otras historias de usuario. Esta historia consiste en visualizarlo. En la pagina de @frontend/gestion-neumaticos/src/features/storage/pages/storage-page.tsx visualizar el stock de cada centro de almacenamiento. Algo útil podría ser que se pueda acceder al detalle de cada neumático dentro del stock. Para ello se podría reutilizar @frontend/gestion-neumaticos/src/features/tires/components/tire-detail-dialog.tsx"
- L2 (exploración): el filtro `centro` no mira la situación y el envío a reparación no limpia el centro → el stock se lista con `centro` + `situacion=EN_STOCK`. Features no se importan entre sí → la ficha se inyecta como `renderTirePicker`. `ROUTE_ACCESS` vedaba `/storage` al lector; la historia pide "cualquier nivel de acceso" (backend ya lo permite).
- L3 (corrección del usuario): "Está bien que cada página tenga 10 centros, pero el panel izquiero debería tener su propio scroll, por ejemplo mostrar 5 y para ver los demás debés scrollear. Además la vista de mobile no se ve correctamente [...] Además lo importante que es ver los neumáticos en la vista de mobile tenes que scrollear hasta el fondo. Fijate si puedes probarlo en el navegador." → desktop: lista con scroll propio de 5 tarjetas; mobile: tira horizontal de centros, grilla `grid-cols-1` (el ancho ya no desborda), stock sin tarjeta exterior y total a la derecha. Verificado con Chrome headless (lector, 1345×680 y 360×740): 5 de 10 centros visibles con scroll, sin desborde horizontal, la tabla del stock entra en pantalla en mobile, la ficha abre y no muestra "Ingresar a centro".
- L4 (corrección del usuario): "en el panel de la izquierda la barra de scroll es la genérica del navegador. Usar el componente de scroll area de shadcn. Responder además qué se debería ver en el panel izquierdo si no habría items de centros de almacenamiento en la BD? Un componente empty?" → la lista usa `ScrollArea` (`orientation="both"`: vertical desde `lg`, horizontal en mobile); sin centros, la página muestra un único `EmptyState` a todo el ancho en lugar de las dos columnas. Verificado en Chrome headless (desktop y mobile; el caso vacío con la respuesta del endpoint simulada).
