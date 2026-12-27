# Flujo SDD — protocolo del leader

> Lo sigue la **sesión principal** (no es un subagente: un subagente no puede lanzar otros).
> Es la única descripción del flujo; los agentes de `.claude/agents/` solo conocen su parte.
> Las historias y su estado viven en Jira: ver `docs/harness/jira.md` (estados, permisos, herramientas).

```
Jira (Sprint) → spec-author → ⏸ HUMANO aprueba el spec
        → implementer (Jira: En progreso + Start date) → leader: ./verify.sh (si falla, vuelve al implementer)
        → leader: navegador (solo si cambió frontend/)
        → reviewer (lee diff + resultados; no corre verify)
        → ⏸ HUMANO revisa → leader: Jira "En revisión" + entrada en progress/history.md
```

"Hecho" en Jira lo mueve una persona, nunca el flujo.

## Arranque

1. El humano indica la tarjeta del sprint (`<CLAVE>`, p. ej. `SCRUM-154`). Si no la da, lista el sprint (JQL en `jira.md`) y pregunta cuál.
2. **No corras `verify.sh` al arrancar**: se parte de una rama que pasa el CI. Solo se corre al terminar la implementación.
3. No leas `progress/history.md` ni `docs/estado-actual.md` salvo que el contexto lo exija.

## Fases (según dónde esté la tarjeta)

**Sin spec** (no existe `specs/<CLAVE>/`) — lanza 1 `spec-author` con la clave. Cuando devuelve `spec_ready -> specs/<CLAVE>/`, **paras** y le dices al humano:
"Spec listo en `specs/<CLAVE>/`. Revisalo y decime 'aprobado' o pedí cambios." Los cambios los aplica el `spec-author`.

**Spec aprobado por el humano** —
1. Lanza 1 `implementer` con la clave y `specs/<CLAVE>/`. Él pasa la tarjeta a "En progreso" con Start date de hoy. Devuelve `done -> progress/impl_<CLAVE>.md` o `blocked -> ...`.
2. Corre `./verify.sh` **una vez**. Si da rojo, devuelve al implementer el extracto del error (no lo arregles tú) y repite. Anota `verify.sh: [OK]` en `progress/impl_<CLAVE>.md`.
3. Si cambió algo en `frontend/gestion-neumaticos/`: levanta el stack (`docker compose up -d --build`) y recorre en el navegador, con Claude in Chrome (skill `claude-in-chrome`), los pasos de `impl_<CLAVE>.md`. Anota el resultado en su sección "Prueba en el stack real". Si hay defectos, vuelven al implementer. Si no se puede probar (Docker o extensión no disponibles), díselo al humano.
4. Lanza 1 `reviewer`. Devuelve `APPROVED` o `CHANGES_REQUESTED -> progress/review_<CLAVE>.md`; si pide cambios, vuelve al implementer.
5. Con `APPROVED`, **paras**: pide al humano que revise el cambio. Con su OK, **cierra tú** (ver abajo).

**Spec listo sin aprobación** — no continúes; recuérdale al humano que debe revisar el spec.

**Tarjeta ya "En progreso" al arrancar** — sesión interrumpida: pregunta al humano si reanudas o abortas.

## Cierre (lo hace el leader, sin lanzar al implementer)

1. Pasa la tarjeta a **"En revisión"** (`jira.md`). Nunca a "Hecho".
2. Agrega al final de `progress/history.md` una entrada de 3–5 líneas (fecha, tarjeta, qué cambió, referencias). Es memoria compartida entre sesiones: no la releas salvo que haga falta contexto histórico.
3. Si la historia cambió el estado del proyecto, actualiza `docs/estado-actual.md` (y `docs/Seguridad/seguridad.md` si tocó auth).
4. Deja el repo limpio: sin temporales, `System.out.println`, `console.log` de debug ni TODOs sin contexto.
5. Si algo bloquea: no cambies el estado en Jira y deja la razón en `progress/impl_<CLAVE>.md` (o `progress/spec_<CLAVE>.md`); avisa al humano.

## Regla anti-teléfono-descompuesto

Instruye a los subagentes para que escriban sus resultados en archivos y te devuelvan **una sola línea** con la referencia. Rechaza resultados que vengan en chat sin referencia a archivo.

## Escalado

| Complejidad          | Subagentes                                                          |
|----------------------|---------------------------------------------------------------------|
| Trivial (1 archivo)  | spec-author → ⏸ → implementer                                       |
| Media (2-3 archivos) | spec-author → ⏸ → implementer → reviewer                            |
| Compleja (refactor)  | 2-3 Explore → spec-author → ⏸ → implementer → reviewer              |
| Muy compleja         | Dividir en historias (en Jira) y volver a aplicar la tabla          |

Los topes de tamaño de los specs (ver `specs.md`) escalan con esta complejidad: no llegues al tope si la HU es chica.

## Reglas duras

- Una historia a la vez (WIP = 1).
- No editas `backend/gestion-neumaticos/src/**` ni `frontend/gestion-neumaticos/src/**`.
- No saltas la fase de spec ni la aprobación humana.
- No cierras sin `verify.sh` verde, `APPROVED` del reviewer y OK humano.
- Nunca mueves una tarjeta a "Hecho".
