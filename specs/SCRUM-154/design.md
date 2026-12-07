# Design — SCRUM-154 (HU-33) historial de trazabilidad de un neumático

## 1. Contrato

**`GET /api/v1/neumaticos/{publicId}/eventos?page=&size=`** — `LECTOR` (los tres niveles). 200 `Page<EventoNeumaticoDTO>` vía `PaginacionConfig` (`VIA_DTO`, 10 por defecto, máximo 20 recortado en silencio). Orden fijo `fecha` desc + `id` desc: el `sort` del cliente se ignora (el historial solo tiene sentido cronológico inverso; una whitelist de un valor no aporta). Errores: 400 si no es UUID; 401; 404 `EntidadNoEncontradaException` si el neumático no existe o tiene baja lógica.

`EventoNeumaticoDTO` (plano, sin ids internos): `tipo`, `fecha`, `comentario`, `proveedor`, `unidad` (patente), `posicion`, `conductor`, `registradoPor` (`common.auditoria.AuditorDTO`). Cada campo viene solo en los tipos que lo llevan (resto `null`). Se modelan los subtipos que se registran: compra, asignación, desasignación y, desde la integración con HU-39, ingreso a stock (`ENVIO_STOCK`, campo `centroAlmacenamiento`). Siguen pendientes reparación, regreso de stock, baja y otros.

Controlador en `trazabilidad` (dueño de los datos). Resuelve `publicId` → id interno con un método nuevo de `neumaticos.api.NeumaticoApi` (excluye baja lógica); `registradoPor` se resuelve una vez por página con `AuditoresResolver`, que pasa a usar la función `SECURITY DEFINER` `usuarios.resolver_auditores` (aprobada), porque Editor y Lector solo leen su propia fila de `usuarios` (V4).

**Frontend**: la ficha (`TireDetailDialog`) pasa a tener `Tabs` "Ficha" | "Historial"; el botón deshabilitado "Ver historial" del footer desaparece ("Ver ubicación" sigue). El historial usa `useInfiniteQuery` (`["tires", "history", publicId]`, `getNextPageParam` = `number + 1` mientras `!last`), habilitado solo con la pestaña activa, y muestra las páginas acumuladas. Estados: `Skeleton` en la primera carga; `Empty` sin eventos; `Empty` + Reintentar si falla la primera página; si falla una página siguiente, se conservan los eventos ya cargados y se muestra un aviso inline con Reintentar en lugar del botón. "Mostrar más" (`Button` outline, ancho completo) solo si `hasNextPage`; mientras trae la página, deshabilitado con `Spinner` y texto "Cargando…". El botón y su aviso de error son el componente `LoadMore`, compartido con el diálogo de ingreso a un centro (HU-39); sus textos están en `loadMore.*`.

Cada evento es un `TraceCollapsible` dentro de `Trace`: `TraceIcon`, `TraceTitle` = etiqueta + resumen, `TraceDescription` = fecha corta (`date-fns`, locale de i18n). Contenido desplegado: `dl` con los datos del tipo, conductor solo si viene, comentario, "Registrado por" (nombre y apellido o "Usuario desconocido") y fecha/hora completa. En mobile el diálogo va a ancho completo; el título trunca y la fecha corta siempre se ve.

El evento más reciente (índice 0 de la primera página) lleva un `Badge` "Último evento" en su línea; los de "Mostrar más" no.

**Extensibilidad**: un único mapa `tipo → { ícono, etiqueta i18n, resumen(evento), filas de detalle }` en `features/tires/lib/tire-event-types.ts`; hoy compra (`ShoppingCart`), asignación (`CircleArrowDown`), desasignación (`CircleArrowUp`) e ingreso a stock (`Warehouse`, resumen y fila con el centro). Un tipo desconocido usa el fallback genérico (`Circle`, etiqueta "Evento", sin resumen) y muestra igual auditoría y comentario.

**Agregar un tipo de evento** (lo hace cada HU que lo registre): backend, subtipo de `EventoNeumatico` con sus columnas y CHECK en su migración, campos en `EventoNeumaticoDTO` y su mapeo en `EventoNeumaticoMapper`; frontend, campos en el tipo TS, una entrada en el mapa e i18n `history.types.*` (es/en); tests, mapeo del subtipo e integración del historial con ese tipo.

Componentes: **Trace** (elegido; ícono, título, hora y detalle colapsable). **Sheet** y **Drawer** descartados: apilarían un modal sobre la ficha (Sheet tapa todo en mobile; Drawer incómodo en desktop) y el CA pide una pestaña. "Cargar más": se buscó `load more` en `@shadcn` (estilo base-luma) y no existe componente; se usa `Button` + **Spinner** (existe en base-luma, no instalado). **A instalar**: `npx shadcn@latest add trace spinner` (no sobrescribir `collapsible`). Reutilizados: `tabs`, `dialog`, `scroll-area`, `skeleton`, `empty`, `button`, `alert`.

## 2. Archivos

Backend (`.../gestion_neumaticos/`):
- `db/migration/V21__historial_neumaticos.sql` — lectura y función (§3).
- `trazabilidad/repository/EventoNeumaticoRepository.java` — página del historial por neumático.
- `trazabilidad/domain/dto/EventoNeumaticoDTO.java`, `trazabilidad/mapper/EventoNeumaticoMapper.java` — DTO y mapeo por subtipo.
- `trazabilidad/service/HistorialNeumaticoService{,Impl}.java` — caso de uso.
- `trazabilidad/controller/HistorialNeumaticoController.java` — endpoint.
- `neumaticos/api/NeumaticoApi.java`, `neumaticos/service/NeumaticoApiImpl.java` — id interno por `publicId` activo.
- `usuarios/service/AuditoresResolverImpl.java` (+ repositorio) — usar la función.

Frontend (`src/`):
- `components/ui/{trace,spinner}.tsx` — vía CLI.
- `features/tires/api/tires-api.ts`, `hooks/use-tire-history.ts` — tipo, request e infinite query.
- `features/tires/lib/tire-event-types.ts` — mapa tipo → presentación + fallback.
- `features/tires/components/{tire-detail-dialog,tire-history}.tsx` — pestañas, línea de tiempo, "Mostrar más".
- `lib/i18n/locales/{es,en}/tires.json` — `history.*`, `detail.tabs.*`.

Docs: `docs/Seguridad/seguridad.md` 2.10 (fila del GET) y 2.11 (SELECT del historial y función).

## 3. Migración

`V21`: `GRANT SELECT` sobre `trazabilidad.eventos_neumatico` a administrador/editor/lector + política permisiva `FOR SELECT USING (true)` (la restrictiva de V11 ya exige autenticación). Función `usuarios.resolver_auditores(uuid[])` `STABLE SECURITY DEFINER` que devuelve solo `public_id`, `nombre_usuario`, `nombre_apellido`; `REVOKE` de `PUBLIC`, `EXECUTE` a los tres roles. Sin columnas ni tablas nuevas.

## 4. Desvíos de convención

- Los eventos no extienden `AuditableEntity`: son inmutables y los escribe el sistema; su auditoría es `usuario` + `fecha`.
- Orden fijo sin whitelist (§1).
- El nombre de los firmantes se expone a Editor y Lector (solo usuario y nombre y apellido).

## 5. Alternativas descartadas

- **Snapshot del nombre del usuario**: cambia los publicadores y no cubre eventos ya guardados.
- **Paginación numerada**: corta el hilo de la línea de tiempo.
- **Ruta `/api/v1/trazabilidad/...`**: el recurso es hijo del neumático (ejemplo de `CLAUDE.md`).
