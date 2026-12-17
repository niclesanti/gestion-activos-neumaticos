package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto;

import java.util.UUID;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;

/**
 * Servicio activo del listado paginado, para elegirlo como destino (HU-36): el domicilio, si lo tiene,
 * distingue servicios con el mismo nombre.
 */
public record ServicioReparacionOpcionDTO(
    UUID publicId,
    String nombre,
    Integer cantidadNeumaticosEnReparacion,
    DomicilioResponseDTO domicilio
) {

}
