# Review — HU-36 SCRUM-155 (segunda revisión, tras alinear con "Ingresar a centro")
**Veredicto:** APPROVED

## CA sin cobertura / tasks pendientes
(ninguno) — T0 a T11 en [x]; CA5 a CA12 con tests backend; CA12 UI, CA13 y CA14 son frontend (lint/typecheck/build OK; navegador a cargo del humano). verify backend OK (996 tests); el rojo de `npm audit` (vite, GHSA-p4f5-76q4-ffq7) es ajeno al cambio.

## Problemas encontrados
(ninguno)

## Verificado en esta vuelta
- `store-tire-dialog.tsx`: la extracción a `PagedOptionList` + `flattenPages` es fiel al markup anterior (skeleton x5, error con reintento, vacío, tarjeta h-16 con domicilio truncado y tooltip, badge "Actual" por `publicId`, stock, `LoadMore`, `disabled` mientras envía). Sin cambio de comportamiento.
- Reparación sigue el patrón de centros: `GET ?page=` con `@GetMapping(params = "page")`, orden fijo `nombre,id`, domicilio por lote solo de los que lo tienen, tamaño por defecto/máximo de `PaginacionConfig`; `useInfiniteQuery` bajo `["tires"]`; `UbicacionOperativaDTO.deServicio` espeja `deCentro`.
- Listado sin `?page=` intacto (`listar()` sin paginar, sin domicilio), con tests `sinPageNoCambiaElListado` y `lista`.

## Observaciones menores (no bloquean)
- Pendiente del leader: `CLAUDE.md` (`tires.repair`, V23, GET `/servicios-reparacion`) y `docs/estado-actual.md`.
- Riesgo conocido, fuera de alcance: `NeumaticoApiImpl.montar` no bloquea el neumático.
