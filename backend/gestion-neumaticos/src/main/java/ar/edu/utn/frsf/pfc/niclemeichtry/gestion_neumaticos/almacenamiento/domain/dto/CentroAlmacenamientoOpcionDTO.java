package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.dto;

import java.util.UUID;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;

/**
 * Centro activo del listado paginado, para elegirlo como destino (HU-39): el domicilio distingue centros con el
 * mismo nombre.
 */
public record CentroAlmacenamientoOpcionDTO(
    UUID publicId,
    String nombre,
    Integer cantidadNeumaticosEnStock,
    DomicilioResponseDTO domicilio
) {

}
