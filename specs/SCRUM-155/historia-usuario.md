# HU-36 - Registrar el envío de neumáticos a un servicio de reparación

**Historia**: Como Editor o Administrador, quiero registrar el envío de un neumático a un servicio de reparación externo, para dejar constancia formal de qué unidades fueron derivadas, a qué proveedor y cuándo.

**Criterios de Aceptación** (literales):

- CA1: Dado que un Editor o Administrador selecciona un neumático que se encuentre actualmente en stock o en el buffer de espera, y un servicio de reparación de destino, cuando confirma el envío, entonces el sistema debe registrar un evento de envío a reparación, actualizando su ubicación operativa a "en reparación" en dicho servicio y retirándolos del stock del centro de almacenamiento o de la unidad de transporte correspondiente.
- CA2: Dado que un Editor o Administrador registra el envío de un neumático a reparación, el sistema debe solicitarle indicar el tipo de reparación solicitada (hombros, recapado, vulcanizado, u otros), quedando dicho dato almacenado en el evento de envío, sin modificar aún el estado técnico del neumático.
- CA3: Dado que se intenta enviar a reparación un neumático que se encuentra actualmente montado en una unidad de transporte, el sistema debe invalidar la acción y solicitarle al usuario que primero desmonte el neumático.
- CA4: Dado que un usuario con nivel de acceso Lector intenta acceder a esta funcionalidad, entonces el sistema debe denegar el acceso a dicha pantalla o funcionalidad.

Precisiones verificables:

- CA5: Enviar un neumático "En espera" a un servicio activo indicando el tipo de reparación responde 200 con la ficha: situación "En reparación", ubicación = ese servicio, sin centro ni posición; el servicio suma 1 neumático en reparación. [CA1]
- CA6: Enviar un neumático "En stock" responde 200 como en CA5 y su centro de origen resta 1 en su stock. [CA1]
- CA7: Tras el envío, el historial del neumático tiene un evento de envío a reparación con el servicio (id y nombre), el tipo de reparación, la fecha y el usuario responsable. [CA1, CA2]
- CA8: Sin tipo de reparación, o con uno fuera de la lista, responde 400 sin cambios ni evento. [CA2]
- CA9: El envío no cambia el estado técnico ni la cantidad de recapados del neumático. [CA2]
- CA10: Un neumático "Montado" responde 409 con `ExceptionInfo` cuyo mensaje pide desmontarlo primero, sin cambios de situación, de stock, del contador del servicio ni evento. [CA3]
- CA11: Un neumático "En reparación" o "De baja" responde 409 sin cambios ni evento. [CA1]
- CA12: El Lector recibe 403 al registrar el envío y en la ficha del neumático no ve la acción. [CA4]
- CA13: En la ficha, con permiso y "En espera" o "En stock", "Enviar a reparación" abre un diálogo para elegir servicio y tipo (obligatorios); cancelar no cambia nada; al confirmar, la ficha muestra "En reparación" en ese servicio y se notifica el éxito. [CA1, CA2]
- CA14: Si está "Montado", la acción está deshabilitada en la ficha e indica desmontarlo primero. [CA3]

**Notas / Supuestos**:

- "Buffer de espera" = "En espera" (recién comprado o desmontado, HU-11/32): no ocupa posición de ninguna unidad; solo el "En stock" se retira de su centro.
- Fuera de alcance: reingreso de reparación, historial (HU-33), página "Reparaciones", conductor que traslada, envío en lote.
- Sin runner de tests en el frontend: CA12 (UI), CA13 y CA14 se verifican con lint + typecheck + build y navegador.

**Preguntas abiertas** (decide el humano):

1. Esta rama no contiene HU-39 (SCRUM-157, sin mergear), que el spec reutiliza. Propuesta: rebasarla sobre `feature/registrar-neumatico-centro-almacenamiento` antes de implementar.
2. Tipos: la tarjeta dice "u otros", el diagrama `NINGUNO`. Propuesta: hombros, recapado, vulcanizado, otros.
3. Comentario del envío: propuesta, opcional para todo tipo. ¿Obligatorio con "Otros"?
4. Servicio dado de baja: propuesta 404 y no se lista.
5. Plural del título/CA1: propuesta, un neumático por envío; el lote, otra tarjeta.

**Decisiones del humano (2026-12-07):** spec aprobado con estas respuestas.
1. Se espera a que el compañero mergee SCRUM-157 (HU-39) a `main`; recién entonces se rebasa esta rama y se implementa (migración `V22`).
2. Tipos: hombros, recapado, vulcanizado y otros; si surgen más, se suman después al catálogo.
3. El comentario del envío es opcional para todo tipo.
4. Servicio dado de baja: 404 y no se lista.
5. Un neumático por envío; el lote queda para otra tarjeta.
