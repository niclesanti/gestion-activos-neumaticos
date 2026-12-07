# HU-39 - Registrar el ingreso de un neumático a un centro de almacenamiento

**Historia**: Como Editor o Administrador, quiero registrar el ingreso de un neumático a un centro de almacenamiento, para sumarlo al inventario de ese centro y mantener actualizada su ubicación operativa.

> Tarjeta sin descripción en Jira: historia según el título; criterios aportados por el humano.

**Criterios de Aceptación** (literales):

- CA1: Dado que un Editor o Administrador selecciona un neumático disponible (recién comprado, recién desmontado de una unidad o recién reparado) y un centro de almacenamiento de destino, cuando confirma el ingreso, entonces el sistema debe registrar un evento de stock, sumar el neumático al inventario de dicho centro y actualizar su ubicación operativa.
- CA2: Dado que se intenta ingresar a un centro de almacenamiento un neumático que se encuentra en reparación, o montado en una unidad, entonces el sistema debe impedir la operación (o requerir primero su egreso del estado anterior).
- CA3: Dado que el editor selecciona un neumático que se encuentra en otro centro de almacenamiento, entonces el sistema debe registrar un evento de stock, sumar el neumático al inventario de dicho centro y actualizar su ubicación operativa.
- CA4: Dado que un usuario con nivel de acceso Lector intenta acceder a esta funcionalidad, entonces el sistema debe denegar el acceso a dicha pantalla o funcionalidad.

Precisiones verificables:

- CA5: Ingresar un neumático "En espera" a un centro activo responde 200 con la ficha actualizada: situación "En stock", ubicación = ese centro, sin unidad, posición ni servicio; el stock del centro sube en 1. [CA1]
- CA6: Tras el ingreso, el historial del neumático tiene un evento de stock con el centro de destino (id y nombre), la fecha y el usuario responsable. [CA1, CA3]
- CA7: Un neumático "Montado" o "En reparación" responde 409 con `ExceptionInfo`, sin cambios de situación, de stock ni evento. [CA2]
- CA8: Un neumático "En stock" en otro centro responde 200: queda en el centro de destino, el destino suma 1 y el centro de origen resta 1; se registra un único evento de stock. [CA3]
- CA9: El Lector recibe 403 al registrar el ingreso y en la ficha del neumático no ve la acción. [CA4]
- CA10: En la ficha del neumático, con permiso y si está "En espera" o "En stock", la acción "Ingresar a centro" abre un diálogo para elegir el centro de destino; nada se ejecuta hasta confirmar y cancelar no cambia nada. Al confirmar, la ficha muestra el nuevo centro y se notifica el éxito. [CA1, CA3]
- CA11: Si el neumático está "Montado" o "En reparación", la acción no se puede ejecutar desde la ficha e indica que primero debe egresar de su situación actual. [CA2]

Correcciones posteriores pedidas por el humano:

- CA12: En el diálogo de ingreso, el centro donde está el neumático se identifica por su identificador (no por nombre): queda deshabilitado con "Actual" aunque haya otros con el mismo nombre, y cada tarjeta muestra el domicilio para distinguirlos. [CA3]
- CA13: El diálogo muestra los centros paginados: alto para 5 tarjetas con scroll y "Mostrar más" si quedan páginas. El selector de centro de "Montar neumático" (HU-31) sigue ofreciendo todos los centros. [CA1, CA3]
- CA14: El evento de ingreso a stock se ve en la pestaña "Historial" de la ficha, con el nombre del centro. [CA1, CA3]

**Notas / Supuestos**:

- "Disponible" (CA1) = situación "En espera": así quedan el neumático recién comprado (HU-11) y el recién desmontado (HU-32); el reingreso desde reparación es otra HU.
- Base: HU-31/32 (montar/desmontar), HU-14 (ficha) y alta de centros, ya implementadas.
- Fuera de alcance: egreso de un centro sin destino, página "Almacenamiento" con el inventario por centro, conductor que traslada el neumático, baja operativa. (La consulta del historial es HU-33; el evento de ingreso a stock ya se muestra ahí, ver CA14.)
- Sin runner de tests en el frontend: CA9 (UI) y CA10 a CA14 (UI) se verifican con lint + typecheck + build y prueba en navegador.

**Preguntas abiertas** (decide el humano):

1. Ingresar al **mismo** centro en el que ya está: propuesta 409 sin cambios. ¿O 200 idempotente sin evento?
2. Neumático con estado o situación "De baja": propuesta 409 (no disponible). ¿De acuerdo?
3. En el traslado (CA3), ¿el evento debe guardar también el centro de origen? Propuesta: solo el destino (el origen se deduce del evento anterior).
4. Tipo de evento: propuesta `ENVIO_STOCK` para todo ingreso (también el traslado); `REGRESO_STOCK` queda para el egreso. ¿Es esa la semántica?
5. ¿Hace falta disparar el ingreso también desde la página "Almacenamiento" (hoy placeholder) o alcanza con la ficha del neumático?
