package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto;

import java.util.UUID;

/** Servicio activo para elegir el destino de un envío (sin contacto ni domicilio). */
public record ServicioReparacionListadoDTO(
    UUID publicId,
    String nombre,
    Integer cantidadNeumaticosEnReparacion
) {

}
