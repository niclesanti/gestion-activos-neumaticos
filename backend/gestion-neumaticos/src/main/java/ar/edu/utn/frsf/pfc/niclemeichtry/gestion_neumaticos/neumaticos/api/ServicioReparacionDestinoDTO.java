package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api;

/**
 * Servicio de reparación al que se envió un neumático.
 *
 * @param id     id interno del servicio.
 * @param nombre nombre del servicio en ese momento.
 */
public record ServicioReparacionDestinoDTO(Long id, String nombre) {

}
