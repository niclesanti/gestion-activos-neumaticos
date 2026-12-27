# Implementación SCRUM-156 (HU-37 - Auditar las unidades entregadas a reparación)

## Resumen

Jira: tarjeta en "En progreso" y Start date 2026-12-22. Sin migración. No se corrió `./verify.sh` completo (pedido del leader); solo chequeos puntuales, todos en verde.

**Backend**
- `GET /api/v1/servicios-reparacion/{publicId}/neumaticos` (`hasRole('LECTOR')`), `Page<NeumaticoEnReparacionDTO>` (10/20, `VIA_DTO`): `publicId, numeroSerie, marca, estadoActual, tipoReparacion, fechaEnvio` (los dos últimos `null` si el evento aún no se registró). 404 si el servicio no existe o tiene baja lógica; 400 `ParametroInvalidoException` si el `sort` no es `numeroSerie` ni `fechaEnvio`.
- `neumaticos.api`: `NeumaticoApi.buscarEnReparacion(servicioId, Pageable)` + `NeumaticoEnServicioDTO`; consulta derivada con `@EntityGraph(marca)` (servicio, situación `EN_REPARACION`, sin baja).
- `trazabilidad.api` (nueva interfaz nombrada `api`): `EnvioReparacionApi.ultimosEnvios(servicioId, ids)` + `EnvioReparacionResumenDTO`; una consulta JPQL por lote (envíos al servicio, de más viejo a más nuevo; el último gana).
- `reparacion`: `ServicioReparacionService.listarNeumaticosEnReparacion`, `OrdenNeumaticosEnReparacion` (lista blanca), repo `findByPublicIdAndDeletedAtIsNull`, endpoint en `ServicioReparacionController`.
- **Decisión del implementer, orden por fecha de envío** (documentada en `design.md` 1.1): por serie, la base ordena y pagina; por fecha, se traen todos los neumáticos del servicio (`Pageable.unpaged(sort)`), un lote de eventos, se ordena en memoria (estable, sin evento siempre al final, desempate por serie y publicId) y se corta la página con total exacto. Viable porque el universo son los neumáticos que un servicio tiene afuera ahora; no requirió decisión de producto ni migración. `design.md` y `tasks.md` actualizados (todo `[x]`).

**Frontend** (`/repairs`, "Reparaciones", abierta a los tres niveles)
- `lib/access.ts`: se quita `ROUTES.repairs` de `ROUTE_ACCESS`. `router.tsx` pasa `renderTireDetail`. Sin nueva acción en `ACTION_ACCESS` (es solo lectura).
- `features/repairs/{api,hooks,components,pages}`: lista paginada de servicios (badge con el contador del servicio) y panel con el total de neumáticos contados, tabla con Serie (ordenable), Marca, Estado, Tipo de reparación (badge con ícono), Enviado (ordenable; fecha, "hace N días" y tooltip con fecha y hora; "—" sin evento), `Skeleton`, vacío, error con reintento, `TablePagination` y fila que abre la ficha. Query keys bajo `["tires","repairs",…]`.
- i18n es/en: `repairs.json` reescrito (se quitó `empty`); tipos y estados salen de `tires:`.

**Docs**: fila del `GET` en `docs/Seguridad/seguridad.md` 2.10.

## Trazabilidad

- CA1/CA3 (200 con serie, marca, estado, tipo y fecha; total = neumáticos contados) → `AuditoriaNeumaticosEnReparacionIntegrationTests.listaPorSerie` (los tres roles, PostgreSQL real con RLS), `NeumaticosEnReparacionServiceTest.porDefectoOrdenaPorSerie`, `ServicioReparacionControllerTest.neumaticosEnReparacion`, `NeumaticoApiImplTest.buscaEnReparacion`, `EnvioReparacionApiImplTest.ultimoEnvioPorNeumatico`.
- CA4 (solo los en reparación en ese servicio; no otra situación, no otro servicio, no con baja) → `AuditoriaNeumaticosEnReparacionIntegrationTests.listaPorSerie` (datos: EN_STOCK con referencia, con baja lógica, en otro servicio, envío a otro servicio ignorado).
- CA5 (servicio inexistente o con baja → 404) → `AuditoriaNeumaticosEnReparacionIntegrationTests.servicioInexistenteODeBaja`, `NeumaticosEnReparacionServiceTest.servicioInexistente`, `ServicioReparacionControllerTest.neumaticosDeServicioInexistente`.
- CA6 (Lector, Editor, Administrador 200; sin token 401) → `ServicioReparacionControllerTest.neumaticosEnReparacion` (parametrizado por rol), `neumaticosSinToken`; en integración, `listaPorSerie` por cada `NivelAcceso`.
- CA7 (10 por defecto, máximo 20, total y páginas) → `ServicioReparacionControllerTest.neumaticosEnReparacion` (tamaño por defecto), `neumaticosEnReparacionDocumentada` (size=50 se recorta a 20, REST Docs `servicio-reparacion-neumaticos`), `AuditoriaNeumaticosEnReparacionIntegrationTests.paginaPorSerie`.
- Orden por serie y por fecha, sin evento al final, estabilidad, `sort` inválido → 400 → `NeumaticosEnReparacionServiceTest` (`serieDescendente`, `fechaAscendente`, `fechaDescendente`, `fechaPagina`, `fechaIgualDesempataPorSerie`, `ordenInvalido`), `AuditoriaNeumaticosEnReparacionIntegrationTests.ordenaPorFecha` / `ordenInvalido`, `ServicioReparacionControllerTest.neumaticosOrdenInvalido`.
- Envío sin evento registrado (decisión 5) → `NeumaticosEnReparacionServiceTest.porDefectoOrdenaPorSerie`, integración `listaPorSerie` (tipo y fecha `null`).
- CA9 backend (servicio sin neumáticos, total 0) → `AuditoriaNeumaticosEnReparacionIntegrationTests.servicioSinNeumaticos`, `NeumaticosEnReparacionServiceTest.sinNeumaticos`.
- CA8 / CA9 (UI) → (frontend) lint + typecheck + build en verde y navegador (ver pasos abajo).
- Modularidad (`reparacion → trazabilidad.api`, sin ciclos) → `ModularityTests` verde.

Chequeos corridos: `mvn -B test -Dtest='NeumaticosEnReparacionServiceTest,ServicioReparacionServiceImplTest,EnvioReparacionApiImplTest,NeumaticoApiImplTest,ServicioReparacionControllerTest,AuditoriaNeumaticosEnReparacionIntegrationTests,ModularityTests'` → 78 tests, BUILD SUCCESS. Frontend: `npm run lint -- --fix`, `npm run typecheck`, `VITE_API_URL=http://localhost:8080 npm run build` sin errores. `./verify.sh` pendiente para el leader (no se corrió).

## Pasos para el navegador

Stack con `docker compose up -d --build`; `http://localhost:3000`. Usuarios de seed: `victoria.lector` / `Lector.1234`, `victoria.editor` / `Editor.1234`, `victoria.administrador` / `Admin.1234`. Datos: crear un servicio en Configuración > Servicios de reparación y enviar 3 o 4 neumáticos desde la ficha en `/tires` (acción "Enviar a reparación", con tipos distintos y días distintos si se puede).

1. Como **lector**: el ítem "Reparaciones" aparece en la navegación (sidebar y, si corresponde, barra móvil) y `/repairs` abre (antes lo bloqueaba). Lista de servicios a la izquierda con badge "N en reparación"; el primero queda elegido.
2. Panel del servicio (CA8): total grande = cantidad de neumáticos, tabla con Número de serie, Marca, Estado, Tipo de reparación (badge con ícono) y Enviado (fecha + "hace N días"; tooltip con fecha y hora). Sin comentario ni usuario por fila.
3. Orden: clic en "Número de serie" alterna asc/desc; clic en "Enviado" ordena por fecha (asc primero) y otro clic invierte; cambiar de orden vuelve a la página 1. Con más de 10 neumáticos, probar la paginación en ambos órdenes (sin repetidos ni salteados).
4. Clic en una fila abre la ficha del neumático (HU-14); cerrarla vuelve a la tabla.
5. Servicio sin neumáticos en reparación (CA9): total 0 y aviso "Sin neumáticos en reparación".
6. Evento todavía sin registrar: si se llega a ver un envío recién hecho, tipo y fecha muestran "—" (el humano quiere ver cómo queda).
7. Enviar un neumático desde `/tires` (editor) y volver a `/repairs`: el contador del servicio y el panel se refrescan solos.
8. Cambiar idioma a inglés y comprobar textos y fechas.
9. Rol que **no** debe ver la acción: no hay acciones de escritura en `/repairs`; verificar que el lector no ve "Enviar a reparación" en la ficha abierta desde esta página. Con `victoria.lector` el endpoint responde 200 (consola de red sin 401/403 ni errores).

## Notas para el leader

- **CLAUDE.md**: actualizar la descripción de acceso del frontend ("`ROLE_LECTOR` `/home`, `/transport-units` y `/tires` … y `/settings`") para agregar `/repairs` (HU-37, solo lectura); `ROUTE_ACCESS` hoy solo conserva `ROUTES.audit` (admin). Mencionar que `/repairs` pasó de placeholder a la página de auditoría y que recibe `renderTireDetail` desde `router.tsx` (igual que `/storage`). En backend: `trazabilidad` ahora expone la interfaz nombrada `trazabilidad.api` (`EnvioReparacionApi`, `EnvioReparacionResumenDTO`); `neumaticos.api` suma `buscarEnReparacion`/`NeumaticoEnServicioDTO`; `reparacion` depende de `neumaticos.api` y `trazabilidad.api`.
- **docs/estado-actual.md**: registrar HU-37 (SCRUM-156) en `reparacion`, `neumaticos` y `trazabilidad`, y `features/repairs` en el frontend; endpoint nuevo `GET /api/v1/servicios-reparacion/{publicId}/neumaticos`.
- Sin migración ni cambios de GRANTs/RLS (lectura con los `SELECT` existentes).

## Bloqueos

Ninguno.

## Verificación (leader)
- verify.sh --frontend: [OK] (npm ci, lint, typecheck, build, audit). Backend: `mvn -B verify` con JDK 21 (./mvnw no descarga Maven en esta máquina): 1025 tests, 0 fallas, cobertura >= 85 %, BUILD SUCCESS. Prueba en navegador: pendiente (la hace el humano).
