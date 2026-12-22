# HU-37 - Auditar las unidades entregadas a reparación

**Historia**: Como usuario del sistema (cualquier nivel de acceso), quiero auditar la cantidad de neumáticos entregados a cada servicio de reparación, para controlar de forma transparente el trabajo realizado por los proveedores externos y detectar discrepancias entre lo enviado y lo efectivamente reingresado.

**Criterios de Aceptación** (literales):

- CA1: Dado que un usuario consulta un servicio de reparación específico, cuando accede a su detalle, entonces el sistema debe mostrar la cantidad total de neumáticos actualmente en reparación en dicho servicio, junto con su detalle individual.
- CA2: La lista de resultados debe soportar paginación.

Precisiones verificables:

- CA3: Consultar los neumáticos de un servicio activo responde 200 con los neumáticos que están "En reparación" en ese servicio, cada uno con número de serie, marca, estado técnico, tipo de reparación pedido y fecha del envío; el total informado es la cantidad de esos neumáticos. [CA1]
- CA4: No figuran neumáticos en reparación en otro servicio, ni los que están en otra situación aunque conserven la referencia al servicio, ni los que tienen baja lógica. [CA1]
- CA5: Un servicio inexistente o dado de baja responde 404 con `ExceptionInfo`. [CA1]
- CA6: Lector, Editor y Administrador obtienen 200; sin token, 401. [Historia]
- CA7: El resultado es paginado: 10 por página por defecto, como máximo 20 (un tamaño mayor se recorta), con el total de elementos y de páginas. [CA2]
- CA8: En la interfaz, cualquier nivel de acceso ve el listado paginado de servicios activos con su carga; al elegir uno ve el total de neumáticos en reparación y la tabla paginada con serie, marca, estado, tipo de reparación y fecha del envío; cada fila abre la ficha del neumático. [CA1, CA2]
- CA9: Un servicio sin neumáticos en reparación muestra total 0 y un aviso de vacío. [CA1]

**Notas / Supuestos**:

- Depende de HU-36 (envío a reparación, ya en develop): el tipo y la fecha son los del evento de envío del historial.
- Fuera de alcance: reingreso de reparación, alerta automática de discrepancias, búsqueda o filtros dentro del servicio, exportación.
- Sin runner de tests en el frontend: CA8 y CA9 se verifican con lint + typecheck + build y navegador.

**Preguntas abiertas** (decide el humano; entre paréntesis, la propuesta por defecto):

1. Dónde vive la pantalla: el pedido menciona la ficha del servicio en Configuración > Servicios de reparación, pero esa pestaña hoy solo tiene el alta (el listado es un TODO). (Página "Reparaciones" con el mismo esquema que "Almacenamiento" de HU-40, abierta al Lector; Configuración sigue siendo el catálogo.)
2. Orden del detalle. (Por número de serie, como el stock de HU-40; ordenar por fecha de envío obligaría a paginar desde el historial.)
3. ¿Mostrar comentario y usuario del envío en cada fila? (No: se ven en el historial de la ficha, a un clic.)
4. Total del detalle: neumáticos contados vs. contador del servicio. (El detalle muestra los contados; la tarjeta del listado, el contador.)
5. Envío recién hecho cuyo evento todavía no se registró (es asíncrono). (Se lista igual, con tipo y fecha vacíos: "—".)

**Decisiones del humano (2026-12-22):** spec aprobado con estas respuestas.
1. La pantalla de auditoría es una página propia ("Reparaciones", como "Almacenamiento" de HU-40, abierta al Lector). Configuración > Servicios de reparación sigue siendo solo el catálogo.
2. El detalle debe poder ordenarse **por número de serie y por fecha de envío** (cambia la propuesta: el implementer debe resolver cómo ordenar por fecha, que vive en el evento `ENVIO_REPARACION`, y actualizar design.md y tasks.md).
3. No se muestran comentario ni usuario del envío en cada fila.
4. El detalle muestra los neumáticos contados; la tarjeta del listado, el contador del servicio.
5. Envío recién hecho sin evento registrado: se lista igual con tipo y fecha vacíos ("—"). El humano quiere ver cómo queda.
