package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Ingreso de un neumático a un centro de almacenamiento (HU-39).
 *
 * @param centroPublicId identificador público del centro de destino.
 */
public record IngresoCentroRequestDTO(
    @NotNull(message = "es obligatorio")
    UUID centroPublicId
) {

}
