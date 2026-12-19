# SCRUM-140 — Versionado y release automático con release-please en main

Feature branch `feature/versionado-automatico`. Una sola versión para todo el repo (backend + frontend), tags `vX.Y.Z`, primera release `v0.1.0`.
Flujo actual: las features entran a `develop` y `develop` llega a `main` por PR (merge commit). release-please corre en cada push a `main`, mantiene un PR de release y, al aceptarlo, crea tag + GitHub Release.

## Specs

- S1 (historia): "Configurar librería de versionado y release automático con la librería release-please."
- S2: "Cuando se acepta un PR en la rama main, se produce el versionado."
- S3: "Usaremos la convensión de versionado semántico y comenzará en v0.1.0"

## Tasks

- T1 [S1-S3] inline — `.github/workflows/release-please.yml` (push a `main`, `googleapis/release-please-action@v4`, permisos `contents`/`pull-requests`/`issues: write`), `release-please-config.json` (paquete raíz `simple`, `initial-version` 0.1.0, `bump-minor-pre-major`, secciones del CHANGELOG en español, `extra-files`: versión de `pom.xml`, `package.json` y `package-lock.json` del frontend) y `.release-please-manifest.json`; marcador `x-release-please-version` en el `pom.xml`; docs (AGENTS.md, `docs/deploy/decisiones-despliegue.md`). Risk: item 5 (CI/release). Commit: 422bb84 (ci: Versionado y release automático con release-please.)
- T2 [S1-S3] — Configuración del repo en GitHub: habilitar "Allow GitHub Actions to create and approve pull requests" (hoy `can_approve_pull_request_reviews=false`; sin esto release-please no puede abrir el PR). Requiere autorización humana. Hecho con `gh api` (autorizado en L3): `can_approve_pull_request_reviews=true`, permisos por defecto siguen en `read`.
- T3 [S1-S3] gentle-ai-verify — Verificación: JSON/YAML válidos, `release-please release-pr --dry-run` contra la rama remota (requiere la rama pusheada), PR de release esperado `v0.1.0`. Resultado: config válida contra el schema de release-please 17.13.1 (ajv), YAML parsea; updaters probados localmente (pom 0.1.0 sin tocar el parent 4.1.1, package.json y ambos campos de package-lock.json); dry-run contra la rama: "release 0.1.0", CHANGELOG `## 0.1.0` con Funcionalidades/Correcciones/Documentación, 6 archivos. gentle-ai-verify: S1-S3 met, sin bloqueantes. Review nativa (RDD) no disponible: `gentle-ai` no está instalado. `./verify.sh` verde (backend y frontend).

## Log

- L1 (pedido original): "implementar la tarea SCRUM-140. Si hay dudas las resolvemos. Si necesitas que haga algo manualmente puedes pedirmelo o pedir que te autorice algo, pero de cualquier manera tienes acceso al repo mediante github cli."
- L2 (exploración): sin tags ni release previa; `main` tiene 5 commits y está muy atrás de `develop`; protección de `main`: 1 aprobación requerida, sin checks requeridos (el PR de release, creado con `GITHUB_TOKEN`, no dispara el CI, pero no bloquea el merge). Versiones actuales: `pom.xml` 0.0.1-SNAPSHOT, `package.json` 0.0.1. Los PR a `main` se mergean con merge commit: release-please lee los commits individuales (`feat:`/`fix:`) y descarta los "Merge pull request". El Dockerfile copia `target/*.jar`, así que cambiar la versión del pom no lo rompe.
- L3 (decisiones del usuario): plan aprobado; "Sí, cambialo vos con gh" (setting de Actions); CHANGELOG de v0.1.0 con "Todo el historial"; "Pusheá la feature branch vos" (sin PR ni merge).
