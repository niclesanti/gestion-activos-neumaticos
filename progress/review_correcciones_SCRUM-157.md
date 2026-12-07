# Review — Correcciones SCRUM-157 / SCRUM-154 (working tree sin commit)
**Veredicto:** CHANGES_REQUESTED

Motivo único: falta el `[OK]` de `./verify.sh`. En el código no se encontraron problemas que bloqueen.

## CA sin cobertura / tasks pendientes
(ninguno): CA12 a CA14 y CA6 (ingreso a stock) tienen test backend y prueba en navegador registrada; no quedan tasks `[ ]`.

## Problemas encontrados
1. `progress/impl_correcciones_SCRUM-157.md:35` — dice "No se corrió `./verify.sh`". Es regla dura del reviewer y del checklist de `docs/harness/conventions.md`. `mvn clean verify`, lint, typecheck y build cubren casi todo; falta el paso `npm audit --omit=dev --audit-level=high` y el resultado `[OK]` anotado. Corregir: correr `./verify.sh` y anotar la salida en el informe. Si queda en verde y el código no cambia, no hace falta tocar nada más.

## Observaciones menores (no bloquean)
- `backend/gestion-neumaticos/src/test/java/ar/edu/utn/frsf/pfc/niclemeichtry/gestion_neumaticos/neumaticos/controller/NeumaticoControllerTest.java:63,65` — `import ...JsonFieldType;` duplicado; borrar uno.
- `frontend/gestion-neumaticos/src/features/tires/hooks/use-store-tire.ts` (`waitForNewEvent`) — si el historial nunca se cargó no hay reintentos: abrir la pestaña justo después de ingresar puede mostrarlo sin el evento hasta el próximo refetch.
- `CLAUDE.md` — la lista de migraciones no menciona `V22` (ya anotado por el implementer; lo resuelve el leader).
- Swagger con dos handlers sobre el mismo path: revisar la salida de `/api-docs` (no verificada).
- Vista móvil sin probar.
