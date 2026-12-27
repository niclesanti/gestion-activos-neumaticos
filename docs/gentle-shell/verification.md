# Verificación

> El agente no dice "funciona", lo demuestra. La verificación completa es **una sola corrida**
> de `./verify.sh` al terminar la implementación; durante el trabajo solo se corren chequeos puntuales.

## Nivel 1 — Ciclo de desarrollo (implementador, mientras trabaja)

Solo lo mínimo para la task en curso, sin Maven completo:

```bash
cd backend/gestion-neumaticos && ./mvnw -B test -Dtest=ClaseTest   # Docker en marcha (Testcontainers)
cd frontend/gestion-neumaticos && npm run typecheck && npm run lint
```

Todo servicio, controlador, mapper y migración nuevos llevan test: camino feliz, un camino de error
(404/409/400/403…), autorización (rol mínimo y rechazo de uno inferior) y, si hay migración,
`AutorizacionBaseDatosTests` (RLS) y `ModularityTests` verdes. Controladores: `@WebMvcTest` con
`SecurityConfig` real; repositorios/RLS: Testcontainers (PostgreSQL real, nunca H2). El frontend
no tiene runner de tests: se cubre con lint + typecheck + la comprobación en navegador.

## Nivel 2 — `./verify.sh` (una vez, al terminar del implementar)

Replica `.github/workflows/ci.yml` solo para lo que cambió en la rama desde que salió de `develop`:
backend `./mvnw -B verify` (tests + JaCoCo ≥ 85 %), frontend `npm ci` (si hace falta), lint, typecheck,
build y `npm audit`. Opciones:
`--backend`, `--frontend`, `--all`; base configurable con `VERIFY_BASE`. Muestra `[OK]`/`[FAIL]` y un
extracto del error; el log completo queda en `.verify-logs/` (ignorado por git). Si algo falla, se
arregla y se vuelve a correr; no se cierra con rojo. El implementer puede correrlo una vez antes de
entregar para no devolver algo roto.

## Anti-patrones

- ❌ "Agregué el endpoint, debería funcionar." → falta test ejecutable.
- ❌ Test que solo verifica que no lanza excepción → debe comprobar status, cuerpo, header o estado persistido.
- ❌ H2 o mocks de la base en tests de integración.
- ❌ Bajar el umbral de JaCoCo, excluir clases, `@SuppressWarnings` o `eslint-disable` para "pasar".
- ❌ Editar una migración Flyway existente → se crea una nueva.
- ❌ Cerrar la feature sin `./verify.sh` verde.
- ❌ Correr `verify.sh` completo en cada edición o al arrancar la sesión.
