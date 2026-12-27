package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api;

import java.time.Instant;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;

/**
 * Último envío de un neumático a un servicio de reparación, según el historial.
 *
 * @param tipoReparacion tipo de reparación que se pidió (puede ser {@code null} en eventos sin tipo).
 * @param fecha          momento del envío.
 */
public record EnvioReparacionResumenDTO(TipoReparacion tipoReparacion, Instant fecha) {

}
