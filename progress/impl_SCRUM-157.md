# Implementación SCRUM-157 — HU-39 Ingresar un neumático a un centro de almacenamiento

## Resumen

Jira: tarjeta en "En progreso" y Start date 2026-12-06.

Backend
- `V21__eventos_stock.sql`: `centro_almacenamiento_id` y `nombre_centro_almacenamiento` en `trazabilidad.eventos_neumatico`, con `CHECK` (ambas no nulas solo para `ENVIO_STOCK`). Sin GRANTs nuevos.
- `PUT /api/v1/neumaticos/{publicId}/centro-almacenamiento` (`hasRole('EDITOR')`, body `{centroPublicId}`), 200 con `NeumaticoDetalleDTO`. `NeumaticoServiceImpl.ingresarACentro`: bloquea el neumático (`PESSIMISTIC_WRITE`), valida con `estaDisponible()` (409 `NeumaticoNoDisponibleException`), resuelve el centro (404), mismo centro = 409, delega el movimiento de stock al puerto, aplica `Neumatico.ingresarAStock` y publica `NeumaticoIngresadoAStock`.
- Puerto `StockCentroAlmacenamiento.ingresarNeumatico(destinoId, origenId)` (+ `CentroStockDTO`), implementado en `almacenamiento`: bloquea los centros por id ascendente, resta del origen, suma al destino, 404 si el destino no existe o tiene baja.
- Trazabilidad: `EventoStock` (`ENVIO_STOCK`) y `StockNeumaticoListener` (`@Async @TransactionalEventListener`, `ComoSistema`).
- Decisiones del humano aplicadas: mismo centro 409; "De baja" 409; el evento guarda solo el destino; un único `ENVIO_STOCK` también en el traslado.
- `docs/Seguridad/seguridad.md` 2.10: fila del `PUT`.

Frontend
- `lib/access.ts`: acción `tires.store` (admin/editor).
- `tires-api.ts` `storeTire`, `hooks/use-store-tire.ts` (guarda la ficha devuelta e invalida `["tires"]`).
- `tire-detail-dialog.tsx`: botón "Ingresar a centro" en el footer (solo con `tires.store`): habilitado en espera/stock, deshabilitado con tooltip si está montado o en reparación, oculto si está de baja. `ComingSoonButton` pasó a `DisabledActionButton` con motivo.
- `store-tire-dialog.tsx`: lista de centros como tarjetas (`RadioGroup` en `ScrollArea`), "Hoy en: …", centro actual deshabilitado con badge "Actual" (solo si su nombre es único, la ficha no trae el id del centro), `Empty` sin centros, "Ingresar"/"Trasladar", estados de carga y manejo de 409/404/403.
- i18n es/en (`tires.json`: `store.*` y `detail.actions.store*`). No se instaló ningún componente nuevo.

## Trazabilidad

- CA5 → `IngresoCentroAlmacenamientoIntegrationTests.ingresaDesdeEspera`, `NeumaticoServiceImplTest.IngresarACentro.enEspera`, `NeumaticoControllerTest.IngresarACentro.ingresa`, `NeumaticoTest.ingresaAStock`, `StockCentroAlmacenamientoImplTest.ingresaSinOrigen`
- CA6 → `IngresoCentroAlmacenamientoIntegrationTests.ingresaDesdeEspera` y `restriccionDelEvento` (CHECK de V21), `StockNeumaticoListenerTest.guardaElIngreso`
- CA7 → `IngresoCentroAlmacenamientoIntegrationTests.rechazados`, `NeumaticoServiceImplTest.IngresarACentro.noDisponible` / `estadoDeBaja` / `mismoCentro`, `NeumaticoControllerTest.IngresarACentro.noDisponible`
- CA8 → `IngresoCentroAlmacenamientoIntegrationTests.trasladaEntreCentros` e `ingresoDoble` (bloqueo), `StockCentroAlmacenamientoImplTest.trasladaEntreCentros` / `bloqueaPorIdAscendente`, `NeumaticoServiceImplTest.IngresarACentro.traslado`
- CA9 (backend) → `NeumaticoControllerTest.IngresarACentro.lectorNoIngresa` (403), `IngresoCentroAlmacenamientoIntegrationTests.lectorNoIngresa` (la base niega el UPDATE al rol lector)
- CA9 (UI) → lint + typecheck + build + navegador: el Lector no ve "Ingresar a centro"
- CA10 → (frontend) lint + typecheck + build + navegador: el diálogo no ejecuta hasta confirmar, cancelar no cambia nada, la ficha muestra el nuevo centro y hay toast
- CA11 → (frontend) lint + typecheck + build + navegador: montado / en reparación muestra la acción deshabilitada con tooltip
- Migración/RLS → `AutorizacionBaseDatosTests` y `ModularityTests` verdes.

Corridos (puntuales): `NeumaticoTest, NeumaticoServiceImplTest, StockCentroAlmacenamientoImplTest, StockNeumaticoListenerTest, NeumaticoControllerTest` (85 OK); `IngresoCentroAlmacenamientoIntegrationTests, ModularityTests, AutorizacionBaseDatosTests, AsignacionNeumaticoIntegrationTests` (88 OK); `npm run lint`, `npm run typecheck` y `VITE_API_URL=... npm run build` sin errores. `./verify.sh` no se corrió (lo hace el leader).

## Pasos para el navegador

Usuarios de seed: `victoria.administrador` (`Admin.1234`), `victoria.editor` (`Editor.1234`), `victoria.lector` (`Lector.1234`). Ruta: `http://localhost:3000/tires`, abrir la ficha de un neumático (clic en la fila).

1. Editor/administrador, neumático "En espera" (CA10): el footer muestra "Ingresar a centro"; abre el diálogo con la serie en el título y los centros con su stock. "Ingresar" está deshabilitado hasta elegir uno. Cancelar cierra sin cambios. Elegir un centro y "Ingresar": toast de éxito, la ficha pasa a "En stock" con ese centro, y en el listado la fila muestra el centro (el stock del centro subió en 1; verlo en Configuración > Centros de almacenamiento o en el filtro de centro).
2. Mismo neumático, ya "En stock" (CA3/CA8): el diálogo dice "Hoy en: <centro>", ese centro aparece deshabilitado con badge "Actual", el botón dice "Trasladar". Elegir otro: la ficha muestra el nuevo centro; el stock del origen baja 1 y el del destino sube 1.
3. Neumático "Montado" o "En reparación" (CA11): "Ingresar a centro" aparece deshabilitado; con hover o foco el tooltip dice "Primero desmontalo de la unidad" / "Primero reingresalo de la reparación".
4. Neumático "De baja": la acción no aparece.
5. Lector (CA9): en la ficha de cualquier neumático no aparece "Ingresar a centro" (solo los botones "Próximamente").
6. Sin centros registrados: el diálogo muestra el estado vacío.

## Bloqueos

Ninguno.

Notas para el leader
- `NeumaticoApiImpl.montar` (HU-31) no bloquea el neumático; un montaje concurrente con un ingreso podría pasar ambas validaciones (riesgo ya anotado en el design, fuera de alcance).
- `CLAUDE.md` (lista de acciones de `ACTION_ACCESS` y migraciones hasta `V21`) y `docs/estado-actual.md` quedan para el leader.

## Verificación (leader)
- verify.sh: [OK] frontend (npm ci, lint, typecheck, build, audit). Backend: ./mvnw no descarga Maven en esta máquina; se corrió `mvn -B verify` con JDK 21: 886 tests, 0 fallas, cobertura >= 85 %, BUILD SUCCESS.
