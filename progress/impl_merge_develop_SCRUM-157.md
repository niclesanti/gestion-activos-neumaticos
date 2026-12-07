# Merge `origin/develop` -> `feature/trazabilidad-neumáticos` (HU-33 + HU-39): resolución en `src/`

Sin commit, push, abort ni cambios en Jira. Lo resuelto quedó en el índice (`git add`); no quedan rutas sin mergear.

## Resumen

- `features/tires/api/tires-api.ts`: conviven los tipos y `getTireHistory` (HU-33) con `storeTire` (HU-39).
- `features/tires/components/tire-detail-dialog.tsx`: pestañas "Ficha" | "Historial"; sin "Ver historial"; footer con `StoreAction` y "Ver ubicación" deshabilitado; `StoreTireDialog` fuera del diálogo de la ficha. El botón deshabilitado quedó como `DisabledActionButton` (con `reason`) y se actualizó su comentario.
- `lib/i18n/locales/{es,en}/tires.json`: `history.*` y `store.*` como objetos hermanos. `detail.actions.history` ya no está; `comingSoon` se sigue usando.
- Migración: `git mv V21__historial_neumaticos.sql V22__historial_neumaticos.sql`. Referencias actualizadas en el comentario de `usuarios/repository/UsuarioRepository.java` y en `docs/Seguridad/seguridad.md` (filas del GET, función y tabla). La referencia a `V21` de la fila del PUT es la de `V21__eventos_stock` y se dejó.

## Verificación

| Comando | Resultado |
|---|---|
| `npm run lint` | OK |
| `npm run typecheck` | OK |
| `VITE_API_URL=http://localhost:8080 npm run build` | OK (solo el aviso de chunk > 500 kB) |
| `mvn -B clean verify` (JDK 21.0.10, Maven 3.9.16 de `~/.m2/wrapper/dists`) | BUILD SUCCESS, 922 tests, 0 fallos, 0 errores, cobertura JaCoCo cumplida |

`prettier --check` marca `tire-history.tsx` y `tire-event-types.ts`. El merge no tocó esos archivos y no se modificaron (CI no corre ese chequeo según `CLAUDE.md`). No se corrió `./verify.sh` completo (incluye además `npm audit`) ni se probó en navegador.

## Refresco del historial tras ingresar a stock

- `use-store-tire.ts` invalida `["tires"]`, que por prefijo cubre `["tires","history",publicId]`. Con la pestaña inactiva, la query queda marcada como vieja y se vuelve a pedir al abrirla.
- Riesgo (sin corregir): el evento lo guarda `StockNeumaticoListener` con `@Async` después del commit. Si la pestaña "Historial" está activa al confirmar (el botón del footer se ve en ambas pestañas), el refetch inmediato puede llegar antes del insert y quedar sin el evento nuevo. Con `staleTime` de 30 s se actualiza recién al volver a montar la pestaña pasado ese tiempo, o con otra invalidación. Por lectura de código; no se reprodujo.

## `ENVIO_STOCK` en el historial hoy (no integrado)

Por lectura de código y del `EventoNeumaticoMapperImpl` generado; no hay test del historial con este tipo ni se probó en navegador.

- **Backend:** `GET /api/v1/neumaticos/{publicId}/eventos` no debería fallar, porque `EventoStock` ya es un subtipo JPA. Al no tener `@SubclassMapping`, cae en la rama genérica del mapper: devuelve `tipo = "ENVIO_STOCK"`, `fecha`, `comentario` (hoy null) y `registradoPor`; `proveedor`, `unidad`, `posicion` y `conductor` van null. **El nombre del centro no se expone.**
- **UI:** `getTireEventType("ENVIO_STOCK")` usa el fallback: ícono `Circle`, etiqueta "Evento"/"Event", sin resumen; al desplegar solo "Registrado por" y "Fecha y hora". Si es el más reciente lleva el badge "Último evento". No se sabe qué pasó ni en qué centro.

Falta, según `specs/SCRUM-154/design.md` ("Agregar un tipo de evento") y la regla de `CLAUDE.md`:

1. Backend: subtipo, columnas y `CHECK` ya existen. Falta el campo del centro en `EventoNeumaticoDTO` y en `EventoNeumaticoMapper` su `@SubclassMapping` y método para `EventoStock` (`nombreCentroAlmacenamiento`).
2. Frontend: campo en `TireEvent`; entrada `ENVIO_STOCK` en `lib/tire-event-types.ts` (ícono, etiqueta, resumen, filas); `history.types.ENVIO_STOCK` y la etiqueta del campo del centro en es/en. Conviene revisar `history.empty.description`, que solo menciona compra, montaje y desmontaje.
3. Tests: mapeo del subtipo, servicio/controlador (incluidos los campos de REST Docs si los documenta) e integración del historial con ese tipo. El frontend no tiene runner, así que el render se verifica en navegador.

## Pendiente para el leader

- **Bases locales que ya aplicaron la `V21__historial_neumaticos` de esta rama:** Flyway va a fallar la validación en la versión 21. Hay que recrear el volumen (`docker compose down -v`, borra los datos) o repararlo a mano. Decidirlo con la persona.
- `CLAUDE.md` (lista de migraciones) no menciona `V22__historial_neumaticos`.
- `docs/estado-actual.md`, entrada de HU-33: la advertencia de que una fila sin subtipo JPA rompe el historial ya no aplica a `ENVIO_STOCK` (sigue valiendo para los tipos sin subtipo).
- `specs/SCRUM-154/` y `progress/` siguen nombrando `V21__historial_neumaticos`; se dejaron como registro histórico.
- La regla de `CLAUDE.md` pide integrar cada tipo nuevo al historial en el mismo cambio: `ENVIO_STOCK` queda como deuda de esta integración.

## Bloqueos

Ninguno.
