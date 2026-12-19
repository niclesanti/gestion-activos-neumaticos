# AGENTS.md — Instrucciones para Gentle Shell

> Este archivo es **solo para Gentle Shell / Pi**. Es autosuficiente: todo el contexto del proyecto está acá.

## Qué ignorar (es del flujo SDD con Claude Code)

- **No leas `CLAUDE.md`.** Es el contexto de Claude Code: incluye un rol de "leader" que no aplica a vos y su contenido de proyecto ya está copiado acá. Si cambia algo del proyecto, se actualiza en este archivo.
- No sigas `docs/harness/flujo.md` ni `docs/harness/specs.md`, ni uses `.claude/agents/` (`spec-author`, `implementer`, `reviewer`).
- `specs/` y `progress/` son historial del flujo SDD: podés leerlos como referencia (por ejemplo, el diseño de una historia ya hecha), pero no los crees, edites ni sigas como proceso.
- No tomes una tarjeta que ya se esté haciendo con Claude Code (tiene `specs/<CLAVE>/` sin cerrar o está "En progreso" en Jira sin ser tuya): preguntá. Las tarjetas trabajadas con Gentle Shell llevan `odd/tasks/` propio o la etiqueta `odd` en Jira.

## Reglas del equipo

- **Verificación:** `./verify.sh` replica el CI solo para lo que cambió (`--backend`, `--frontend`, `--all`). Correlo **SOLO** al cerrar, **una vez**; mientras trabajás usá chequeos puntuales (`./mvnw -B test -Dtest=Clase`, `npm run typecheck`, `npm run lint`). Necesita Docker.
- **Cierre:** actualizá `docs/Seguridad/seguridad.md` si tocaste auth. Actualizar AGENTS.md solo si es relevante, mantenerlo optimizado.
- **Alto riesgo en este repositorio**: migraciones Flyway, RLS y GRANTs; autenticación/JWT/autorización; headers de seguridad y CSP; configuración de secretos y despliegue.
- **Aprobación antes de codear (ODD):** cuando trabajas con **ODD** y creas un documento `odd/tasks/<feature>.md` esperá la aprobación explícita del humano antes de escribir código. Una corrección que cambie el alcance o el diseño vuelve a pasar por aprobación.
- Commits en español, estilo corto `type: Sentence.` (p. ej. `feat: Configuración CORS`). Push, PR y merge los hace el humano.
- Una tarjeta de Jira nunca pasa a "Hecho" por un agente (solo una persona); al cerrar queda en "En revisión".

## Mapa de documentación útil

Leé solo lo que necesites.

| Archivo / carpeta | Qué contiene | Cuándo |
|---|---|---|
| `docs/gentle-shell/jira.md` | Integración con Jira (MCP `atlassian`): estados, permisos, herramientas. Las historias viven en el sprint | Al elegir la tarjeta |
| `docs/gentle-shell/verification.md` | Niveles de verificación y `./verify.sh` | Al verificar |
| `docs/gentle-shell/conventions.md` | Convenciones que más se violan | Al implementar o revisar |
| `docs/estado-actual.md` | Qué existe, por módulo y branch | Si necesitás saber qué hay |
| `docs/Entidades del dominio/*.puml` | Diagramas de entidades por módulo | Antes de modelar un módulo backend |
| `docs/Arquitectura/*.puml` | Diagramas de las diferentes vistas de la arquitectura | Antes de modelar un módulo backend o proponer un cambio en la arquitectura |
| `docs/Seguridad/` | Diseño de seguridad, tabla `@PreAuthorize` (2.10), autorización en BD (2.11) | Al tocar auth, endpoints o migraciones |
| `specs/<CLAVE>/`, `progress/history.md` | Historial SDD (solo lectura) | **SOLO** si hace falta contexto histórico |

---

# Project

Web application for managing the lifecycle of tire assets for a logistics company (Ingeniería en Sistemas de Información final thesis project, UTN FRSF). Spanish is the working language for domain terms, UI copy, commit messages and docs. UI copy uses rioplatense voseo ("Ingresá tus credenciales"). Commit messages: short `type: Sentence.` style in Spanish (e.g. `feat: Configuración CORS`).

## Repository layout

Two independent projects in one repo root — not a single build, not a monorepo/workspace:

- `backend/gestion-neumaticos/` — Spring Boot 4.1.1 (Java 21), Maven, own `Dockerfile`.
- `frontend/gestion-neumaticos/` — standalone Vite + React 19 + TypeScript app (tracked by the root repo, no nested git); own `package.json`, `Dockerfile`, `nginx.conf`. Run npm from inside that directory.
- `docs/Entidades del dominio/` — PlantUML entity diagrams, one per Modulith module (`dominio-<modulo>-svc.puml`). **Design source of truth** for entities/fields: check the matching diagram before modeling a module's JPA entities.
- `docs/Seguridad/` — `seguridad.md` (security design + Pendiente list; keep it updated when touching auth), `pruebas-seguridad.md` (OWASP audit and re-test), `despliegue-seguro.md` (manual production setup: Cloudflare TLS/WAF/rate limiting, Tunnel, secrets, backups). `docs/deploy/decisiones-despliegue.md` (deploy and secrets), `docs/Obs&Tel/decisiones-observabilidad.md` (observability).
- `infra/` — `postgres/initdb/01-crear-owner.sh` (runs once on a fresh volume, creates the non-superuser owner) and `observabilidad/` (Alloy, Grafana provisioning, dashboard 19004).
- `.github/` — `dependabot.yml` (maven, npm, docker, compose, actions) and `workflows/ci.yml` (backend `./mvnw verify`; frontend lint, typecheck, build with `VITE_API_URL`, `npm audit --omit=dev --audit-level=high`). `./verify.sh` replicates it locally; if CI changes, change the script. `workflows/release-please.yml` (on push to `main`): release-please keeps a release PR (one SemVer version for the whole repo, tags `vX.Y.Z`, Spanish `CHANGELOG.md`; bumps `version.txt`, the `pom.xml` line marked `x-release-please-version` and the frontend `package.json`/`package-lock.json`); config in `release-please-config.json` + `.release-please-manifest.json`, details in `docs/deploy/decisiones-despliegue.md` 8. Conventional Commit types decide the bump, so keep `feat:`/`fix:` prefixes.
- `.agents/skills/` and `.claude/skills/` — vendored agent skills (`shadcn`, `tailwind-v4-shadcn`, `java-springboot`, `vercel-react-best-practices`, `find-skills`) pinned by `skills-lock.json`. The root `package.json` only holds the `shadcn` CLI devDependency; it is not a workspace root.

### Docker Compose

- **`compose.yaml`** (base, local dev):
  - `postgres` (18-alpine, healthcheck-gated, mounts `infra/postgres/initdb`, `max_connections=20`, `POSTGRES_MEM_LIMIT` default 512m).
  - `migraciones` — one-shot Flyway job (`backend/gestion-neumaticos/Dockerfile.migraciones`, official `flyway/flyway` image, same major as Boot's Flyway); migrates as the owner and exits.
  - `backend` — starts only after `migraciones` succeeds; `SPRING_FLYWAY_ENABLED=false`, `read_only` + tmpfs `/tmp`, `mem_limit` `BACKEND_MEM_LIMIT` default 640m (Dockerfile: `-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError`).
  - `frontend` — `nginx-unprivileged` on 8080, published as 3000, `read_only`.
  - `pgadmin` only with `--profile herramientas`; observability under profiles (see Backend).
  - All ports published on `127.0.0.1` only (8080, 3000, 5432, 5050).
- **`.env`** (gitignored; `.env.example` documents every variable): `DB_NAME`; `DB_USER`/`DB_PASSWORD` (image superuser, only for the initdb script); `DB_OWNER_USER`/`DB_OWNER_PASSWORD` (non-superuser owner, `CREATEROLE`, only the migrations job); `DB_APP_PASSWORD` (role `gn_app`, the only DB credential the backend gets); `FLYWAY_LOCATIONS` (dev adds `filesystem:/flyway/sql/seed-dev`, prod only `filesystem:/flyway/sql/migraciones`); `PGADMIN_EMAIL`, `PGADMIN_PASSWORD`, `SPRING_PROFILES_ACTIVE`, `FRONTEND_URL` (CORS), `VITE_API_URL` (frontend build arg, also in its CSP), `JWT_SECRET` (**base64** of ≥ 32 random bytes: `openssl rand -base64 32`).
- **Secrets as files:** `DB_PASSWORD`, `DB_OWNER_PASSWORD` (postgres via `POSTGRES_PASSWORD_FILE` / `DB_OWNER_PASSWORD_FILE`, read by `01-crear-owner.sh`) and `DB_OWNER_PASSWORD` + `DB_APP_PASSWORD` (`migraciones` reads them from `/run/secrets` and exports `FLYWAY_PASSWORD` / `FLYWAY_PLACEHOLDERS_APP_PASSWORD`) are Compose `secrets:` sourced from `.env`, so they never show in `docker inspect`. Locally the `read_only` backend still receives `JWT_SECRET` and `DB_APP_PASSWORD` as env vars.
- **`compose.deploy.yaml`** (staging/production override: `SECRETS_DIR=<dir> docker compose -f compose.yaml -f compose.deploy.yaml up -d`, Compose ≥ 2.24) switches every secret to `file: ${SECRETS_DIR}/<NAME>` and gives the backend `JWT_SECRET`/`DB_APP_PASSWORD` as files (configtree), removing the env vars with `!reset`. Permissions (dir 700, files 644, written with `printf '%s'`) in `docs/deploy/decisiones-despliegue.md` 5.
- Changing the owner setup requires recreating the volume (`docker compose down -v`): initdb scripts only run on an empty volume.
- To run the backend from the IDE: `docker compose up -d postgres`, then run the app with profile `dev` and the `.env` variables exported (the app then runs Flyway itself as `DB_OWNER_USER`; `application-dev.properties` defaults do not match `.env`).
- `README.Docker.md` is the unmodified Spring Boot scaffolding doc.

## Backend (`backend/gestion-neumaticos/`)

Run Maven from `backend/gestion-neumaticos/` with the wrapper (`./mvnw`, `mvnw.cmd` on Windows):

```
./mvnw spring-boot:run        # run the app
./mvnw test                   # all tests (Docker required: Testcontainers)
./mvnw test -Dtest=ClassName  # a single test class
./mvnw verify                 # tests + JaCoCo coverage gate
./mvnw clean package          # build a jar
```

### Coverage and tests

- **JaCoCo** (`jacoco.version` property) instruments every test run; `verify` writes `target/site/jacoco/index.html` and `jacoco:check` fails if LINE or BRANCH coverage of the bundle drops below **85 %** (`jacoco.cobertura.minima`). Only `GestionNeumaticosApplication` is excluded; `lombok.config` (`lombok.addLombokGeneratedAnnotation = true`) makes JaCoCo skip Lombok code, while MapStruct `*MapperImpl`s are measured — test mappers too (null source and null fields).
- **Fixtures:** use the static methods of `TestDataFactory` (test root package: users per `NivelAcceso`, `usuarioNuevo` for persisting, login DTOs, JWTs/`JwtAuthenticationToken`, `JwtProperties`) instead of `setUp()` methods or per-class builders; extend it when a new module needs fixtures. `@BeforeEach` only for lifecycle wiring (mock-dependent construction, DB reset in integration tests).
- **Integration tests** run against a real PostgreSQL 18 via Testcontainers: import `TestcontainersConfiguration` (creates `gn_owner` with an init script, migrates as that owner and connects as `gn_app`). No `@ServiceConnection` (it would connect as superuser and bypass RLS). The container superuser is used only by tests to prepare data. `@WebMvcTest`s that import `SecurityConfig` need a `@MockitoBean NivelAccesoVigente`.
- Test support: `spring-modulith-starter-test` (module-boundary verification in new module tests) and `spring-restdocs-mockmvc`/`asciidoctor-maven-plugin` (API tests meant to document use Spring REST Docs, already wired in the POM).
- Reference test set (module `usuarios`): Mockito unit tests for the service, `@WebMvcTest` with the real `SecurityConfig` for the controller (REST Docs snippet `auth-login`), `AutorizacionPorRolTest` (role hierarchy with `@PreAuthorize`), `AutorizacionBaseDatosTests` (GRANT/RLS per role against PostgreSQL), `ModularityTests` (`ApplicationModules.verify()`).

### Architecture

- Package root: `ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos` (underscore, not hyphen; see `HELP.md`).
- **Spring Modulith** modular monolith (`spring-modulith-starter-core/jpa/insight`, `spring-modulith-runtime`): top-level packages under the root = modules. Domain modules: `neumaticos`, `conductores`, `usuarios`, `proveedores`, `reparacion`, `trazabilidad`, `unidades_transporte`, `almacenamiento`, plus shared `common`; all have entities. Follow the matching `.puml` diagram and the module-per-package convention for the first real feature in a module. Never reach into another module's package; go through its public API.
- **Public API of a domain module:** subpackage `<modulo>/api/` annotated `@NamedInterface("api")` in its `package-info.java`, containing only the contract other modules use: the `<Entidad>Api` interface and the DTOs that cross it. Every public type in a named-interface package is visible to other modules, so implementations (`<Entidad>ApiImpl`) go in the module's internal `service/` package, never in `api/`. Events for other modules go in their own named interface (e.g. `neumaticos.event`). (`security` predates this and exposes its API from the base package.)
- Cross-cutting infrastructure outside the domain modules:
  - `config/`: `CorsConfig`, `MapstructConfig`, `OpenApiConfig` (declares the `bearerAuth` scheme used by Swagger's "Authorize"), `NormalizacionTexto`.
  - `exception/`: global `@RestControllerAdvice` `ControllerAdvisor` + `ExceptionInfo` + custom exceptions (`CredencialesInvalidasException`, `DemasiadosIntentosException` (429 + `Retry-After`), `EntidadDuplicadaException`, `ForbiddenException`, `OperacionNoPermitidaException`, `ParametroInvalidoException`, `PermisosDenegadosException`, `ServicioSaturadoException` (503 + `Retry-After`), `UnauthorizedException`, `UsuarioNoEncontradoException`). New domain exceptions follow this pattern, named in Spanish.
  - `ControllerAdvisor` does **not** extend `ResponseEntityExceptionHandler` (Modulith's CGLIB proxy can't intercept its `final` method): its generic `Exception` handler keeps status and headers of Spring MVC's `ErrorResponse` exceptions (415, 405, 404…), logged in WARN without stack. Platform exceptions (JDK/Spring/JPA, e.g. `IllegalArgumentException`, `EntityNotFoundException`) never echo their message to the client; only the project's own exceptions do.
- API docs: springdoc-openapi at `/swagger-ui.html` and `/api-docs` (paths set explicitly in `application.properties`).
- Lombok for boilerplate; MapStruct for entity↔DTO (see Mappers).

### Security (`security/`, a Modulith module)

- Public API in the base package: `TokenService`, `TokenEmitido`, `LimitadorIntentosLogin` and the port `NivelAccesoVigente` (implemented by `usuarios`).
- `SecurityConfig`: stateless, CSRF off, CORS from `CorsConfig`; permits `/actuator/health`, `/actuator/info`, swagger/api-docs and `POST /api/v1/auth/login`, everything else `authenticated()`. Adds `Content-Security-Policy: default-src 'none'…` (except swagger paths) and `Referrer-Policy: no-referrer`. The login ignores any incoming Bearer header (custom `bearerTokenResolver`).
- **JWT:** OAuth2 resource server with HS256 (Nimbus, `jwt/JwtConfig`); secret `app.security.jwt.secret` (`JWT_SECRET`, **base64-decoded**; startup fails if not base64 or < 32 bytes); lifetime `app.security.jwt.expiracion` (`PT2H`). Claims: `sub` = user `publicId` (the internal `id` never leaves `usuarios`), `jti`, `iss`, `aud` (`gestion-neumaticos-api`, required by the decoder), `nivelAcceso` (informational only).
- **Authorities come from the database on every request:** `jwt/AutoridadesVigentesConverter` asks `NivelAccesoVigente` (→ `usuarios.nivel_acceso_vigente`) for the current level (whitelisted); unknown user → 401.
- Logout revokes the `jti` into `seguridad.tokens_revocados` (checked by `TokenNoRevocadoValidator` on every request, purged daily).
- Passwords: `PasswordConfig` exposes a `DelegatingPasswordEncoder` with Argon2id at OWASP params (`m=19 MiB, t=2, p=1`; `{argon2}` prefix; needs `bcprov-jdk18on`), wrapped in `PasswordEncoderConcurrenciaLimitada` (semaphore bulkhead → 503).
- `limite/`: login rate limiter (Bucket4j token buckets in a bounded Caffeine cache; `app.security.login.*`: 10 attempts/min per IP, 5 attempts/15 min per normalized identifier — consumed *before* hashing so concurrent bursts can't exceed it, given back on success; 429 + `Retry-After`; in-memory, per instance).
- 401/403 from the filter chain are written as `ExceptionInfo` JSON by `web/JsonSecurityErrorHandler`.
- **Method security** (`@EnableMethodSecurity`) with `RoleHierarchy` ADMINISTRADOR > EDITOR > LECTOR: restrict every new business endpoint with `@PreAuthorize("hasRole('EDITOR')")` etc. (convention table in `docs/Seguridad/seguridad.md` 2.10); a denied role answers 403 `ExceptionInfo` via `ControllerAdvisor`.
- `security/bd/`: `RolBaseDatosDataSource` wraps the app `DataSource`; on every connection checkout runs `set_config('role', gn_<nivel>)` (from the DB-loaded authority, not the token claim) + `set_config('app.usuario_id', <publicId>)`, or resets to `gn_app` with no authenticated user. A startup check refuses to run if the app connects as superuser or a `BYPASSRLS` role.
- `CorsConfig`: only the origin `app.cors.frontend-url` (`FRONTEND_URL`, default `http://localhost:3000`), all standard methods and headers, exposes `Retry-After` and `Location`, **no credentials** (auth is the `Authorization` header, no cookies).

### Profiles and configuration

- `application.properties`: only profile-independent config — `spring.jpa.open-in-view=false` (the login hashes outside any transaction, never holding a pool connection), rate-limit settings, datasource `username` (`gn_app`), Hikari `maximum-pool-size=5` (fixed; Postgres shares a 2 GB instance — raise to 10 only if `Connection is not available` shows up), `spring.jpa.hibernate.ddl-auto=validate` and `spring.config.import=optional:configtree:/run/secrets/` (secrets mounted as files resolve `${JWT_SECRET}`, `${DB_APP_PASSWORD}`…).
- Datasource `url`/`password` live in `application-dev.properties` / `application-prod.properties` (via `SPRING_PROFILES_ACTIVE`): always run with `dev` or `prod`, never with no profile.
- `ddl-auto=validate`: Hibernate creates no tables — **every new entity needs a matching Flyway migration** or startup fails.
- `dev`: runs Flyway itself as `DB_OWNER_USER` (disabled under compose, where `migraciones` does it), Swagger on, SQL logging, DEBUG logs.
- `prod`: Flyway off in the app, Swagger/`/api-docs` off, `server.forward-headers-strategy=native` with client IP from `CF-Connecting-IP` (`CLIENT_IP_HEADER`); `usuarios/config/SinCredencialesPorDefecto` aborts startup if a dev-seed user still has its default password.

### Persistence and migrations

- Spring Data JPA + PostgreSQL only (no H2: migrations use Postgres-specific roles, GRANTs, RLS and functions).
- Flyway (`flyway-database-postgresql`), `src/main/resources/db/migration`, **one Postgres schema per module** (`usuarios`, `seguridad`, `neumaticos`, `trazabilidad`, `conductores`, `common` — seeded provincias, localidades, domicilios —, `proveedores`, `unidades_transporte` — seeded configurations + axles, units, slots —, `reparacion`, `almacenamiento`). List the folder to get the next `V` number. Reference migrations: `V3` (roles and least privilege), `V4`/`V5` (RLS), `V6`/`V7` (`event_publication`), `V9` (`nivel_acceso_vigente`), `V19` (auditing pattern).
- **Never edit an existing migration**; add a new one.
- Callback `afterMigrate__clave_rol_app.sql` sets `gn_app`'s password from the `app_password` placeholder (= `DB_APP_PASSWORD`) on every migrate; dollar-quoted + `format('%L')`, and it must never contain `$${` (Flyway treats it as an escaped placeholder).
- Dev seed `db/seed/dev/R__usuarios_dev.sql` (repeatable, never loads in `prod`): users `victoria.administrador|editor|lector` and `santiago.administrador|editor|lector`, passwords `Admin.1234` / `Editor.1234` / `Lector.1234` per role. All six are checked by `SinCredencialesPorDefecto`: keep both lists in sync.
- Modulith's `event_publication` table is created by Flyway (`V6`, no RLS — framework infrastructure) with least-privilege grants from `V7` (administrador/editor `SELECT, INSERT, UPDATE`; `gn_app` `SELECT, UPDATE, DELETE`; lector nothing); `spring.modulith.events.jpa.schema-initialization.enabled=false` because `gn_app` can't run DDL.

### Database authorization (least privilege, deny by default — `docs/Seguridad/seguridad.md` 2.11)

- Migrations run as the non-superuser owner `gn_owner` (`LOGIN CREATEROLE`, owns the database; created by `infra/postgres/initdb/01-crear-owner.sh` in compose and `src/test/resources/db/test/crear-owner.sql` in tests).
- The app connects as `gn_app` (`LOGIN NOINHERIT`, almost no privileges) and `RolBaseDatosDataSource` switches each connection to `gn_administrador` / `gn_editor` / `gn_lector` (`NOLOGIN`, granted to `gn_app` `WITH INHERIT FALSE, SET TRUE`). Policies identify the user with `seguridad.usuario_actual()`.
- Pre-auth DB access is limited to the `SECURITY DEFINER` functions `usuarios.buscar_para_login` and `usuarios.nivel_acceso_vigente` (only `gn_app` can execute them), reading `tokens_revocados` and deleting only expired tokens.
- **Every new table must, in its own migration:** `ENABLE ROW LEVEL SECURITY`; the `RESTRICTIVE` "requires authentication" policy (`(SELECT seguridad.usuario_actual()) IS NOT NULL`) for the three roles; minimal privileges per role (plus schema/sequence `USAGE`); permissive policies. `AutorizacionBaseDatosTests` fails the build if a table lacks RLS.
- No PostgreSQL enum for `nivel_acceso` (single table, `CHECK` is enough).

### Auditing (HU-43, every business aggregate root)

- Entities extend `common.auditoria.AuditableEntity` (`@MappedSuperclass`; `created_at/by`, `updated_at/by`, `deleted_at/by`, users stored as the `publicId` UUID; no setters, outside the `@Builder`s). Spring Data JPA Auditing fills them (`@EnableJpaAuditing` in `AuditoriaJpaConfig`, `Clock` bean; `security.auditoria.AuditorActual` returns the JWT `sub`, empty under `ComoSistema`).
- Soft delete is `darDeBaja(usuario, fecha)` — never a physical `DELETE`. DELETE endpoints belong to each module's own story.
- The DB backs it up (`V19`): `created_*` is in no `GRANT UPDATE`; INSERT/UPDATE policies require `created_by/updated_by/deleted_by = seguridad.usuario_actual()`; a `CHECK` keeps the deletion pair coherent.
- **A new auditable table must, in its migration:** add the six columns, keep `created_*` out of `GRANT UPDATE`, add the signing policies (as in `V19`); its repository extends `JpaSpecificationExecutor`.
- Every module exposes `GET /api/v1/<recurso>/auditoria` (`hasRole('ADMINISTRADOR')`, paginated `Page<RegistroAuditoriaDTO>` via `PaginacionConfig` `VIA_DTO`; sort whitelist `createdAt|updatedAt|deletedAt` enforced by `OrdenAuditoria` → 400 `ParametroInvalidoException`). Names are resolved once per page by the `common.auditoria.AuditoresResolver` port (implemented by `usuarios.service.AuditoresResolverImpl`); `EnsambladorAuditoria`/`EspecificacionesAuditoria` are the shared assembly and filters.
- Pagination for every paginated endpoint: default size 10, max 20 (`PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO` / `TAMANIO_PAGINA_MAXIMO`); a bigger `size` is silently capped.
- Raw-SQL tests that write to an audited table must sign `created_by`/`updated_by` with `seguridad.usuario_actual()`.
- If a service changes only a child (e.g. the domicilio) it must touch the root so `updated_*` moves.

### REST conventions (always, every controller)

- **Versioned prefix `/api/v1/`** as a full literal in `@RequestMapping` (e.g. `@RequestMapping("/api/v1/neumaticos")`). A breaking change goes in a new `/api/v2/...` mapping while `v1` keeps working.
- **Resources:** plural nouns, lowercase Spanish, kebab-case (`/neumaticos`, `/unidades-transporte`); never verbs — the HTTP method is the action. Instances by `publicId` (`/neumaticos/{publicId}`), never the internal id. Nest only what belongs to the parent (`/neumaticos/marcas`, `/neumaticos/{publicId}/eventos`).
- **Methods and status:** `GET` (200); `POST` → **201 + `Location`** (`ServletUriComponentsBuilder.fromCurrentRequest().path("/{publicId}")…`, see `NeumaticoController`) + the created DTO; `PUT`/`PATCH` (200); `DELETE` (204). Errors always `ExceptionInfo`: 400 validation, 401, 403, 404, 409 duplicate/conflict, 429/503 with `Retry-After`.
- **Filtering, sorting, pagination in query params** (`?estado=NUEVO&sort=fecha,desc&page=0&size=20`), never in path segments.
- **Only exception:** auth actions `/api/v1/auth/login`, `/logout`, `/me` (`SecurityConfig.LOGIN_PATH`).
- Adding or changing a route means, in the same change: the frontend request function (`features/*/api/*-api.ts`, full `/api/v1/...` path), the controller's `@WebMvcTest` (path constant, `Location` assertion and REST Docs `responseHeaders` for creations), the `@PreAuthorize` table in `docs/Seguridad/seguridad.md` 2.10 and, for the login, the Cloudflare rule in `docs/Seguridad/despliegue-seguro.md`.

### Code conventions (always)

- **Logging in services.** Every public service method logs through SLF4J (`@Slf4j`), tidily and never in bulk (these logs are how we debug and trace in prod): `debug` on entry with the relevant parameters; `info` with the outcome of every state-changing operation (public id, user); `warn` on expected business rejections (duplicate, not found, rule violated) right before throwing; `error` only for unexpected failures, passing the exception. `{}` placeholders (no concatenation), one log per fact, no logs inside loops, never passwords, tokens, hashes or other sensitive data. Example: `NeumaticoServiceImpl`.
- **Constants (`static final`) — local by default.** Keep a class-level `static final` only if at least one holds: (1) used in 2+ places of the class or by another class/test; (2) must be a compile-time constant (annotation values like `@Size(max = …)` or `@SecurityRequirement(name = …)`); (3) an immutable object costly to build, created once (`Pattern`, `Set.of`, `Map.of`, `EnumSet`, request matchers); (4) a long literal (SQL, regex, CSP header) that would bury the method body. Otherwise a local `final` in the method (naming a magic number doesn't need class scope; see `PasswordConfig.passwordEncoder`) or inline the literal; a message string used once and asserted by no test is inlined at the `throw`. Visibility `private` by default; package-private only when a test or class of the package uses it; `public` only when another module does (e.g. `OpenApiConfig.BEARER_AUTH`). Never `public static final` for a value used only in its own file. One use means it is not a constant. Applies to test code too, except the shared fixtures of `TestDataFactory`.
- **Mappers.** MapStruct `@Mapper` interfaces (with `lombok-mapstruct-binding`), configured via `MapstructConfig`; never hand-written conversion. Existing: `UsuarioMapper`, `NeumaticoMapper`, `ConductorMapper`, `DomicilioMapper`, `ProveedorMapper`, `UnidadTransporteMapper`, `ServicioReparacionMapper`, `CentroAlmacenamientoMapper`. **Text normalization of a create request (trim, lowercase email, uppercase serial, blank optional = null) lives in the mapper's `toEntity`** via `config/NormalizacionTexto` (`uses = NormalizacionTexto.class` + `@Mapping(..., qualifiedByName = "recortar|opcional|email|mayusculas")`). The service maps first, validates on the entity (duplicates read `entidad.getNombre()` etc.) and only assigns what the mapper ignores by design (ids from other modules via `DomicilioApi`, repository lookups like `marca`, initial operational state) — it never re-sets a field the mapper already copies.

### Module notes

- **`usuarios`** (first real module, the reference): entity `Usuario` (`SEQUENCE` id, `allocationSize = 50` matching the sequence's `INCREMENT BY 50`; `publicId` as Hibernate `@UuidGenerator(VERSION_7)`; `email`/`nombreUsuario` stored lowercase), `NivelAcceso` (`ROLE_ADMINISTRADOR`, `ROLE_EDITOR`, `ROLE_LECTOR`), `NivelAccesoVigenteImpl` (implements the security port), `AuthController` at `/api/v1/auth` (`POST /login`, `POST /logout`, `GET /me`). Login (`AuthServiceImpl.login(request, ip)`, deliberately non-transactional) checks the rate limiter first, always answers the same generic 401, compares against a dummy hash when the user doesn't exist (constant-time, no account enumeration), and logs failures in WARN with IP and normalized identifier.
- **Tire history (SCRUM-154) must cover every event type.** The tire record's "Historial" tab (`GET /api/v1/neumaticos/{publicId}/eventos`, `features/tires` timeline) only knows the event types that already have a JPA subtype: purchase, assignment, unassignment, stock send (`ENVIO_STOCK`, HU-39) and repair send (`ENVIO_REPARACION`, HU-36). Any story adding a new `trazabilidad` event type (repair return, stock return, baja, otros…) must, in the same change: entity subtype + DTO/mapper fields in the backend, its entry in the frontend event-type map (icon, i18n label, summary), i18n in both locales, tests on both sides (mapper/service/controller and timeline rendering), and a browser check. Step list in `specs/SCRUM-154/design.md`.
- **Tire movements (store in a center, send to repair) follow one pattern; copy it for the next ones (repair return, stock return, baja).** `PUT /api/v1/neumaticos/{publicId}/<destino>` in `NeumaticoController` (`hasRole('EDITOR')`, 200 + `NeumaticoDetalleDTO`; 404 destination missing or deleted, 409 `NeumaticoNoDisponibleException` if mounted, in repair or "De baja"). `NeumaticoServiceImpl` locks the tire (`PESSIMISTIC_WRITE`; lock order tire → repair service → center), updates the destination through a port in `neumaticos.api` implemented by the target module (`StockCentroAlmacenamiento` by `almacenamiento`; `EnvioServicioReparacion` by `reparacion.service.EnvioServicioReparacionImpl`, which adds 1 to the service's load), applies the entity transition (`Neumatico.ingresarAStock` / `enviarAReparacion` → `EN_REPARACION`, without touching technical state or recap count) and publishes a `neumaticos.event` (`NeumaticoIngresadoAStock`, `NeumaticoEnviadoAReparacion`) that a `trazabilidad` `@Async @TransactionalEventListener` stores as an event (`EventoStock`; `EventoEnvioReparacion` with service, `TipoReparacion` `HOMBROS|RECAPADO|VULCANIZADO|OTROS` and optional comment, migration `V23`). Sending to repair subtracts from the center only if the tire was `EN_STOCK` and does **not** clear its center reference, so stock queries filter `situacion=EN_STOCK`. `UbicacionOperativaDTO` carries `centroAlmacenamientoPublicId` / `servicioReparacionPublicId` (compare by id, names can repeat). Destination pickers use the paginated `GET` (`?page=` → `Page<…OpcionDTO>` with domicilios fetched in batch via `DomicilioApi.buscarDomicilios`, 10/20, fixed order `nombre, id`; without `page` the plain list stays). Frontend `features/tires`: `StoreTireDialog` / `SendToRepairDialog` share `PagedOptionList` and `lib/flatten-pages.ts`; the action in `TireDetailDialog` is disabled with a tooltip when mounted or in repair and hidden when "De baja" or without permission; history is refetched after the action because the listener is async. Known risk: a concurrent mount can pass both validations (`NeumaticoApiImpl.montar` doesn't lock the tire).

### Observability

- Actuator exposes only `health` and `prometheus`, on a separate **management port 8081** (`MANAGEMENT_PORT`; never published, never routed through the Tunnel) with its own `SecurityActuatorConfig` filter chain (`permitAll` for those two, `denyAll` for the rest); on 8080 `/actuator/**` answers 404.
- Logs also go to a structured **ECS JSON file** (`LOGGING_FILE_NAME=/logs/backend.json`, set by compose, not in properties), read by Grafana Alloy. Metrics carry the tag `application=<name>-<APP_ENTORNO>`. Never add high-cardinality tags.
- Compose services under profiles (a plain `docker compose up -d` doesn't start them): `alloy` (`observabilidad` and `observabilidad-local`; the only piece that also runs in the cloud, pushes to Grafana Cloud) and `prometheus`, `loki`, `grafana` (`observabilidad-local` only; Grafana on `127.0.0.1:3001`, password `GRAFANA_ADMIN_PASSWORD`). Local: `docker compose --profile observabilidad-local up -d`. Config in `infra/observabilidad/`.

## Frontend (`frontend/gestion-neumaticos/`)

npm, plain Vite app. Run from `frontend/gestion-neumaticos/`:

```
npm install       # install deps
npm run dev       # vite dev server
npm run build     # tsc -b && vite build (needs VITE_API_URL set)
npm run lint      # eslint . (add -- --fix for import order)
npm run format    # prettier --write "**/*.{ts,tsx}"
npm run typecheck # tsc --noEmit
npm run icons     # regenerate the brand icon set
npm run preview   # vite preview
```

There is no test runner: UI behavior is verified in the browser.

### Stack

- Vite 8 + React 19 + TypeScript (project references: `tsconfig.json` → `tsconfig.app.json` / `tsconfig.node.json`), Tailwind CSS 4 (`@tailwindcss/vite`), shadcn/ui (`components.json`: `style: "base-luma"`, `baseColor: "neutral"`, icons `lucide`). Entry `src/main.tsx` → `AppProviders` (`src/app/providers.tsx`: `ThemeProvider` → `LanguageProvider`) → `AppRouter` (`src/app/router.tsx`). Alias `@/*` → `./src/*` (in `vite.config.ts` and `tsconfig.app.json`).
- **Base UI, not Radix:** `@base-ui/react` underlies `base-luma`. Compose with Base UI's `render` prop (`<DropdownMenuTrigger render={<Button … />}>`), not `asChild`. Don't copy Radix-era shadcn snippets.
- Add shadcn components with `npx shadcn@latest add <component>` from `frontend/gestion-neumaticos/`.
- Chosen libraries (prefer them over alternatives): `react-router-dom` v7, `@tanstack/react-query` (+ devtools), `axios`, `react-hook-form` + `zod` + `@hookform/resolvers`, `zustand`, `@tanstack/react-table`, `date-fns`, `lucide-react`. **Toasts:** the shadcn Base UI `toast` (`src/components/ui/toast.tsx`), always through `notify` in `src/lib/toast.ts` (`sonner` was removed — never reintroduce it).
- `src/lib/utils.ts` re-exports `cn` from the `cn` package (not `clsx` + `tailwind-merge`). **Always import `cn` from `@/lib/utils`**, never from `"cn"` (it is the `utils` alias in `components.json`).

### Code organization

- **All files under `src/` are kebab-case**, no exceptions; exported components stay PascalCase (`login-card.tsx` exports `LoginCard`). The Linux build is case-sensitive and Windows is not, so a casing slip only fails in Docker/CI.
- **Named exports only.** No `export default` except `src/lib/i18n/index.ts` (the i18next instance). Use inline `export function X()`, not a trailing `export { X }` (`src/components/ui/*` keeps the CLI's trailing style).
- `src/app/` is the composition root: `providers.tsx` (every global provider; `QueryClientProvider` here; `<Toaster />` is mounted inside `LanguageProvider`, outside the router, so toasts work on `/login`) and `router.tsx` (all routes). `src/main.tsx` stays three lines; there is no `src/App.tsx`.
- `src/features/<feature>/{api,components,hooks,pages,schemas,store}/` — create only the subfolders a feature uses. Features: `auth`, `home`, `transport-units`, `tires`, `repairs`, `storage`, `settings`, `audit` (plus settings catalogs as separate features).
- **Dependency rule (ESLint `boundaries/dependencies`):** a feature never imports another feature; `src/components/`, `src/hooks/` and `src/lib/` never import a feature. Only exception: the shell (`src/components/layout/`) may consume `features/auth` (session + logout). Anything two features need moves to `src/components/` or `src/lib/`.
- `src/hooks/` only for generic, domain-free hooks (`use-mobile.ts`); domain hooks go in `features/<feature>/hooks/`.
- `src/components/common/`: app-level shared components that aren't shadcn primitives — `page-header.tsx` (title + subtitle of every section) and `scrollable-tabs-list.tsx` (scrollable tab list for long Spanish labels). Reuse them instead of copying markup.
- `src/components/brand/`: `AppLogo`, `TireIcon`. The app name comes from i18n (`app.name`, `common` namespace), not a constant.
- The app shell lives in `src/components/layout/`: `app-layout.tsx` (wraps all authenticated routes), `app-sidebar`, `app-header`, `nav-breadcrumb`, `nav-user`, `mobile-bottom-nav`. There is no `src/layouts/`.
- **`src/lib/routes.ts` (`ROUTES`)** is the single source of truth for URL paths (never write a path literal twice). **`src/lib/navigation.ts`** is the single source of truth for nav structure (groups with a stable `id`, `NavItem`s with i18n `labelKey`s and `to: AppRoute`); sidebar, breadcrumb and mobile nav derive from it, and `MOBILE_NAV_ITEMS` filters by group `id`, never by position. Adding a section = one entry in `ROUTES`, one in `NAV_GROUPS`, one `<Route>`.
- Routes (`src/app/router.tsx`): `/login` under `GuestOnly`; everything else (`/home`, `/transport-units`, `/tires`, `/repairs`, `/storage`, `/settings`, `/audit`) under `RequireAuth` → `AppLayout` → `RequireRouteAccess`. `/` and unmatched paths redirect to `/home` (a `TODO` notes `*` should render a `NotFoundPage`).
- **Data layer** (implemented by `auth`; follow it in every module): axios instance + interceptors in `src/lib/api/client.ts`, reading `VITE_API_URL` through the validated `src/lib/env.ts` (`.env.development` → `http://localhost:8080`; Docker gets it as build arg because Vite bakes it in); `QueryClient` in `src/lib/api/query-client.ts` (no retries on 4xx); per feature `api/` (request functions), `schemas/` (zod), `hooks/` (react-query). Routes aren't lazy yet (single ~600 kB chunk): switch to `React.lazy` once pages carry real tables and forms.

### Authentication and UI authorization

- The login JWT is kept by `features/auth/store/session-store.ts` (zustand + `persist` in **`sessionStorage`**); `src/lib/api/client.ts` adds `Authorization: Bearer`. Since `src/lib` can't import features, `configureApiClient({ getToken, onUnauthorized })` is wired from `features/auth/api/setup-auth-client.ts`, called once in `providers.tsx`. A 401 (except the login) clears the session and the guards send to `/login` — only if the failed request carried the *current* token (a late 401 from an old token is ignored).
- `useSessionTimeout` (in `RequireAuth`) ends the session after `VITE_SESSION_IDLE_MINUTES` (default 30, validated in `src/lib/env.ts` as `env.sessionIdleMs`) of inactivity — revoking the token via `logout(token)` — and when `expiresAt` is reached. The login form maps 429 to "Demasiados intentos. Esperá N minutos" (from `Retry-After`, via `getRetryAfterSeconds`) and 503 to a busy message.
- `RequireAuth` redirects to `/login` with `state.from`; after login `GuestOnly` (not `LoginCard`, already unmounted) sends to `from` or `/home`. `useSessionSync` validates a restored session against `GET /api/v1/auth/me`, with the user's `publicId` in the query key so no other user's cached response is reused.
- `syncSessionOnPageRestore` handles the bfcache: on `pageshow` with `persisted` it clears the react-query cache and re-reads `sessionStorage` (otherwise "back" after logout revives the old session).
- Logout (`nav-user.tsx`) asks for confirmation (`AlertDialog`), revokes the token in the backend and clears the local session even if that request fails.
- **UI authorization:** `src/lib/access.ts` (`AccessLevel`, `ROUTE_ACCESS`, `canAccessRoute`) is the single source of truth. Sidebar/mobile nav filter via `filterNavGroups`/`filterNavItems`; `RequireRouteAccess` blocks by URL. `ROLE_ADMINISTRADOR` sees everything; `ROLE_EDITOR` everything except `/audit`; `ROLE_LECTOR` `/home`, `/transport-units`, `/tires` (read-only: search and open the ficha, no "Registrar neumático"), `/storage` (stock per center, HU-40) and `/settings` (its other read permissions are not defined yet). Inside `/settings`, `SETTINGS_TAB_ACCESS` filters tabs (Usuarios admin only, other catalogs everyone); `ACTION_ACCESS`/`canPerform` hides business actions. Rule: admin CRUD on everything; editor creates/updates/deletes/searches everything except users; lector read-only. Existing actions (admin/editor): `drivers.create`, `suppliers.create`, `repairServices.create`, `tires.create`, `transportUnits.create`, `transportUnits.assignTire`, `transportUnits.unassignTire`, `tires.store`, `tires.repair`, `storageCenters.create`. Features can't import `features/auth`, so they read the level with `useAccessLevel()` (context in `src/lib/access.ts` provided by `AppLayout`). Settings catalogs are separate features composed into `SettingsPage` by `router.tsx` (`catalogs` prop); `TireDetailDialog` is injected the same way into `StoragePage` (`renderTireDetail`, contract in `src/lib/tire-detail.ts`). Keep `docs/Seguridad/seguridad.md` updated when touching auth.

### Theming, linting and formatting

- `src/components/theme-provider.tsx` is hand-written (not `next-themes`): toggles `light`/`dark` on `<html>`, persists to `localStorage` (`theme`), follows `prefers-color-scheme` for `"system"`, syncs tabs via `storage`, suppresses transitions during a switch, and binds a bare **`d` keypress** as toggle (ignored while typing). `useTheme()` throws outside the provider. `ThemeToggle` is its dropdown.
- `src/index.css` is the single Tailwind v4 CSS-first entry (`@import "tailwindcss"`, `tw-animate-css`, `shadcn/tailwind.css`, `@fontsource-variable/inter`, `@custom-variant dark (&:is(.dark *))`, `@theme inline` tokens mapping `--color-*`/`--radius-*`/`--font-*` to CSS variables, `:root` / `.dark` oklch palettes). Design tokens go here; there is no Tailwind config file.
- Prettier (`.prettierrc`): no semicolons, double quotes, 2 spaces, width 80, `trailingComma: es5`, LF; `prettier-plugin-tailwindcss` sorts classes (stylesheet `src/index.css`), also inside `cn()` and `cva()`.
- ESLint flat config (`eslint.config.js`): `js` recommended + `typescript-eslint` recommended + `react-hooks` + `react-refresh`, plus:
  - `import-x/order`: react → externals → `@/` alias (alphabetical) → relatives, blank line between blocks. Autofixable: never hand-sort, run `npm run lint -- --fix`. Off for `src/components/ui/**`.
  - `boundaries/dependencies`: the layer rule above over `app` | `feature` | `shell` | `shared` (frontend counterpart of Modulith). Both plugins resolve `@/` via `eslint-import-resolver-typescript`; boundaries reads `import/resolver` and import-x reads `import-x/resolver-next` — both settings are deliberate.
- Never use `eslint-disable` to make a check pass.

### Internationalization

- `i18next` + `react-i18next` + `i18next-browser-languagedetector`, es/en, initialized in `src/lib/i18n/index.ts` (imported once from `main.tsx`), configured in `src/lib/i18n/config.ts` (languages, fallback, namespaces, `LANGUAGE_STORAGE_KEY`). Namespaced JSON bundled at build time (`src/lib/i18n/locales/{es,en}/<ns>.json`): **a new feature adds its own namespace file in both locales** instead of growing `common.json`.
- `LanguageProvider` mirrors `ThemeProvider`: i18next owns the language; the provider sets `<html lang>` and syncs tabs via `storage`. `LanguageToggle` is its dropdown. Detection: `localStorage` → `navigator` → `htmlTag`, cached to `localStorage`. `src/lib/i18n/i18next.d.ts` types the resources/namespaces.

### Brand assets, security headers and deployment

- **Generated, never hand-edit:** `npm run icons` (`scripts/generate-icons.mjs`) traces `assets/brand/source-tire.jpg` and writes `src/components/brand/tire-icon-path.ts` plus the `public/` icon set (favicons, light/dark logos, PWA icons, `apple-touch-icon.png`). Change the source image and rerun. `index.html` (`lang="es"`) wires them, the PWA `manifest.webmanifest` and light/dark `theme-color`.
- `scripts/security-headers.mjs` (+ `.d.mts`) is the single definition of the CSP (`script-src 'self'`, `connect-src 'self' <origin of VITE_API_URL>`, `frame-ancestors 'none'`…) and other headers. A `vite.config.ts` plugin emits `dist/_headers` for Cloudflare, so **`npm run build` fails without `VITE_API_URL`** (e.g. `VITE_API_URL=http://localhost:8080 npm run build`); `scripts/nginx-security-headers.mjs` generates the nginx snippet in Docker. No inline scripts or third-party script/connect origins without updating that file.
- Frontend `Dockerfile`: node:22-alpine build → `nginxinc/nginx-unprivileged:1.30-alpine` (non-root, 8080); `nginx.conf` includes the generated `security-headers.conf` in every location, caches `/assets/` as immutable, SPA fallback (`try_files $uri $uri/ /index.html`). `.dockerignore` excludes `.env*` and `.wrangler`. Production: Cloudflare Workers static assets (`wrangler.jsonc`); manual setup in `docs/Seguridad/despliegue-seguro.md`.

## MCP servers

Pi reads them from `.pi/mcp.json` (project config, loaded once the project is trusted; `.mcp.json` is the same set for Claude Code — keep both in sync). Check them with `/mcp` or `pi mcp list`; `atlassian` needs a one-time OAuth sign-in (`/mcp login atlassian`). Tools are reached as `mcp__<server>__<tool>` (via codemode by default):

- **`codebase-memory-mcp`** (local code graph, nothing leaves the machine; also the `codebase-memory` skill). **ALWAYS use it first** to locate files, symbols, references, call paths and to search code; fall back to `grep`/`find`/`read` only for exact-text details inside a file it already located, or when it returns nothing or the index is stale. Tools: `index_repository` / `index_status`, `search_graph`, `search_code`, `get_code_snippet`, `trace_path`, `detect_changes`, `get_architecture`, `query_graph` (Cypher-like). The repo is indexed as one project, `C-development-gestion-activos-neumaticos` (root `C:/development/gestion-activos-neumaticos`, backend and frontend together); every call needs `project`. Re-run `index_repository` with `repo_path` at the start of a session or after big changes (a few seconds). Parse-partial files (Dockerfiles, Flyway `.sql`) may be incomplete: grep them.
  - **Delegation:** MCP tools are reachable only through `codemode` (`tools.mcp__codebase_memory_mcp__*`). The orchestrator locates first and hands subagents the `path:line` evidence; subagents with `codemode` (`gentle-ai-explore`, `gentle-ai-verify`, `gentle-ai-worker`, `jd-fix-agent`) must also use it for any extra search. Reviewers and judges (`review-*`, `jd-judge-*`) have no `codemode`: give them the paths.
- **`atlassian`** (Jira; see `docs/gentle-shell/jira.md`) and **`shadcn`** (component/registry lookups).

If these tools don't show up in a session, say so instead of silently falling back to manual exploration.
