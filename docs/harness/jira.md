# Integración con Jira

> Jira Cloud es la fuente de las historias y de su estado.
> Se accede con el MCP oficial de Atlassian (endpoint v2), declarado en `.mcp.json` (`atlassian`).

## Primera vez (cada colaborador)

1. Abrir Claude Code en el repo y aprobar el servidor `atlassian` si lo pide.
2. `/mcp` → `atlassian` → Authenticate (login OAuth en el navegador). No hay tokens en el repo.

## Datos del sitio

- Sitio: `pfc-isi-frsf-utn-nicle-meichtry.atlassian.net` — `cloudId` `28a933c6-820f-4c58-a0d0-09dba4ee010b`
- Proyecto: `SCRUM` (Team Full Stack UTN). Las historias son de tipo Story y su descripción trae `**Historia:**`, `**Descripción:**` y `**Criterios de Aceptación:**` (lista).
- Campo **Start date**: `customfield_10015` (fecha `YYYY-MM-DD`).
- Los estados y transiciones son globales (desde cualquiera se puede ir a cualquiera, **incluido Hecho**): la regla "nunca Hecho" depende solo de estas instrucciones.

| Estado (status) | Transición (nombre → id) | Quién la usa |
|---|---|---|
| `Sprint` (inicial) | `Por hacer` → 11 | nadie |
| `En progreso` | `En curso` → 21 | implementer |
| `En revisión` | `En revisión` → 31 | leader |
| `Hecho` | `Finalizado` → 41 | **nunca el flujo** (solo una persona) |

Se transiciona por **id** (el nombre de la transición no es el del estado). Para releer los ids: `executeRead` con `name: listJiraIssueTransitions`.

## Estados

| Situación                           | Jira          | Repo                                   |
|-------------------------------------|---------------|----------------------------------------|
| Sin spec                            | Sprint        | —                                      |
| Spec esperando aprobación humana    | Sprint        | `specs/<CLAVE>/` existe                |
| Implementando / verificando / review| En progreso   | `progress/impl_<CLAVE>.md`             |
| Terminado por los agentes           | En revisión   | entrada en `progress/history.md`       |
| Bloqueado                           | (sin cambio)  | razón en `progress/{spec,impl}_<CLAVE>.md` |

`<CLAVE>` es la clave de la tarjeta (p. ej. `SCRUM-154`): nombra `specs/<CLAVE>/` y los informes de `progress/`.

## Quién toca Jira

- `spec-author`: **solo lee** la tarjeta.
- `implementer`: al empezar, pasa la tarjeta a **En progreso** (transición 21) y pone **Start date = hoy**.
- leader: al cerrar (verify verde, reviewer `APPROVED`, OK humano) pasa la tarjeta a **En revisión** (transición 31) y ahí queda.
- **Nadie transiciona a "Hecho"**, ni a ningún otro estado: eso lo hace una persona en Jira.

## Cómo

- Leer: `getJiraIssue` (historia, descripción y criterios están en la **descripción**).
- Transicionar: `transitionJiraIssue` con el `transitionId` de la tabla; la respuesta trae el estado en que quedó la tarjeta: debe ser el esperado. Si falla o queda en otro estado, no improvisar: reportar bloqueo.
- Start date: `editJiraIssue` con la fecha `YYYY-MM-DD` de hoy (`date +%F`).
- Listar el sprint: `searchJiraIssuesUsingJql` con `project = SCRUM AND sprint in openSprints() AND statusCategory != Done`.
