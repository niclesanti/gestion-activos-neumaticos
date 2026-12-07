# HU-33 - Consultar el historial de trazabilidad de un neumático

**Historia**: Como usuario del sistema (cualquier nivel de acceso), quiero consultar el historial detallado y cronológico de eventos de un neumático específico, para conocer su trazabilidad completa desde su ingreso hasta la actualidad.

**Descripción**: El historial debe consolidar, en orden cronológico, todos los tipos de eventos definidos: compra, asignación, desasignación, envío/regreso de servicio técnico, movimientos de stock y baja operativa.

**Criterios de Aceptación**:
- CA1: Dado que un usuario (Administrador, Editor o Lector) accede a la ficha de un neumático y selecciona la pestaña de historial, cuando la pantalla carga, entonces el sistema lista en orden cronológico (del más reciente al más antiguo) todos los eventos registrados para dicho neumático, independientemente de su tipo.
- CA2: Dado que un evento del historial corresponde a una compra, cuando el usuario lo visualiza, entonces el sistema muestra el proveedor asociado.
- CA3: Dado que un evento del historial corresponde a una asignación, cuando el usuario lo visualiza, entonces el sistema muestra la unidad de transporte, la posición involucrada y el conductor asociado (si corresponde).
- CA4: Dado que un evento del historial corresponde a una desasignación, cuando el usuario lo visualiza, entonces el sistema muestra la unidad de transporte, la posición involucrada y el conductor asociado (si corresponde).
- CA5 (**diferido**): Dado que un evento del historial corresponde a un envío a reparación, cuando el usuario lo visualiza, entonces el sistema muestra el servicio de reparación correspondiente y el conductor asociado (si corresponde).
- CA6 (**cumplido solo para el ingreso a stock**; el regreso de stock sigue diferido): Dado que un evento del historial corresponde a un movimiento de stock, cuando el usuario lo visualiza, entonces el sistema muestra el centro de almacenamiento correspondiente y el conductor asociado (si corresponde).
- CA7: Dado que cualquier evento del historial es visualizado, entonces el sistema muestra sus datos de auditoría asociados (usuario y fecha de creación).

**Notas / Supuestos**:
- CA5 y CA6 son el quinto criterio de la tarjeta, partido en dos (uno por destino).
- **CA5 y CA6 quedaron diferidos** (decisión del humano) cuando solo se registraban compra, asignación y desasignación. Actualización: al integrar HU-39 (SCRUM-157) el evento de **ingreso a stock** (`ENVIO_STOCK`) ya está en el historial con su centro (no registra conductor, así que no se muestra ninguno). Siguen pendientes el envío y regreso de reparación (CA5), el regreso de stock, la baja operativa y otros: cada historia que los registre los agrega al historial.
- El historial se muestra por tandas: primero los eventos más recientes y, si hay más, el usuario puede pedir los siguientes ("Mostrar más").
- "Si corresponde": si el evento no tiene conductor, no se muestra ninguno (no se inventa el dato).
- Un neumático inexistente o dado de baja lógica no tiene historial consultable (igual que su ficha, HU-14).
- Fuera de alcance: filtrar el historial y exportarlo.
