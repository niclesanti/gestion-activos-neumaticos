# Review — SCRUM-154 (HU-33)
**Veredicto:** APPROVED

## CA sin cobertura / tasks pendientes
(ninguno). T1–T14 en `[x]`; `verify.sh: [OK]` y prueba en navegador documentadas en `impl_SCRUM-154.md`. CA5/CA6 diferidos por decisión del humano (no hay task que los cubra).
Cobertura: CA1 -> `HistorialNeumaticoControllerTest` (lista, tamaño 10/máx 20, sort ignorado, 404, 400, 401, roles), `HistorialNeumaticoServiceImplTest.ordenFijo`, `HistorialNeumaticoIntegrationTests` (orden, paginación, ignora sort, sin historial) y `AutorizacionBaseDatosTests` (3 roles leen, no escriben; sin sesión no lee). CA2/CA3/CA4 -> `EventoNeumaticoMapperTest` (compra, asignación con/sin conductor, desasignación) + `datosPorTipoYDesempate`. CA7 -> mapper (firmante desconocido / no UUID), `listaOrdenadaConFirmante` por rol, `firmanteEliminado`, `AutorizacionBaseDatosTests.ResolverAuditores`, `AuditoresResolverImplTest`.

## Problemas encontrados
(ninguno)

Verificado contra design.md y CLAUDE.md:
- REST: `/api/v1/neumaticos/{publicId}/eventos`, GET paginado, `@PreAuthorize("hasRole('LECTOR')")`, 404 si falta o tiene baja lógica, `PaginacionConfig` (10/20), orden fijo en el servicio; docs `seguridad.md` 2.10/2.11 actualizadas.
- V21: GRANT SELECT mínimo + política permisiva (la restrictiva de V11 sigue exigiendo autenticación); función `SECURITY DEFINER`, `search_path=''`, solo 3 columnas, `REVOKE ALL FROM PUBLIC` y `EXECUTE` a los tres roles; sin tablas nuevas (no aplica RLS/auditoría nueva).
- Módulos: `trazabilidad` usa `NeumaticoApi` (api pública) y el puerto `AuditoresResolver`; sin accesos a internos; `usuarios` encapsula la función y la proyección `AuditorResuelto`.
- Logging del servicio y de `NeumaticoApiImpl` (debug entrada, warn antes de lanzar 404), consulta de solo lectura sin info (correcto). Sin constantes de clase innecesarias.
- Mapper MapStruct por subtipo con fallback; DTO plano sin ids internos.
- Frontend: kebab-case, exports nombrados, `cn` desde `@/lib/utils` (trace/spinner), boundaries respetados (feature `tires` autocontenida), request con path completo `/api/v1/...`, i18n es/en en paridad (`detail.tabs`, `history.*`), mapa único tipo -> presentación con fallback, estados skeleton/vacío/error/"Mostrar más".

## Observaciones menores (no bloquean)
1. `features/tires/lib/tire-event-types.ts` (antes de `TiresKey`): comentario huérfano "Fila del detalle de un evento..." que pertenece a `TireEventRow`; moverlo.
2. `tire-history.tsx`: `key={`${event.fecha}-${index}`}`; el DTO no trae id, aceptable.
3. Sin probar en navegador: vista mobile y error de red (lo declara el implementador).
4. `trace.tsx` mezcla orden de imports; es código generado por la CLI (regla de import-x apagada en `ui/**`).

## Ajustes tras revisión humana
**Veredicto:** APPROVED

Revisado solo el diff sin commitear.
- `tire-history.tsx`: `events = pages.flatMap(...)` y `isLatest={index === 0}`, así que el badge "Último evento" queda solo en el primer evento de la primera página. Los eventos de "Mostrar más" se agregan al final del arreglo y no lo reciben. Usa `Badge` de `@/components/ui/badge` y el texto sale de i18n (`history.latest`). Los imports respetan el orden y no se tocaron las fronteras de feature.
- i18n: `history.latest` y `detail.description` se actualizaron en es y en, con paridad.
- `tire-event-types.ts`: el comentario de `TireEventRow` ahora está sobre su tipo y la observación 1 de la revisión previa queda resuelta.
- Docs: `design.md` e `impl_SCRUM-154.md` reflejan el cambio. Incluyen `verify.sh` en `[OK]` y la prueba en navegador de los ajustes.
- Sin problemas bloqueantes. Observación menor: el badge no tiene test automático porque el frontend no tiene runner. La verificación documentada en navegador alcanza.
