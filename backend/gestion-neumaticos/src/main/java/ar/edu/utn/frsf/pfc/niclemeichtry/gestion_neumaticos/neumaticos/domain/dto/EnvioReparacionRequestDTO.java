package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto;

import java.util.UUID;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Envío de un neumático a un servicio de reparación (HU-36).
 *
 * @param servicioPublicId identificador público del servicio de destino.
 * @param tipoReparacion   tipo de reparación solicitada.
 * @param comentario       observación opcional del envío.
 */
public record EnvioReparacionRequestDTO(
    @NotNull(message = "es obligatorio")
    UUID servicioPublicId,

    @NotNull(message = "es obligatorio")
    TipoReparacion tipoReparacion,

    @Size(max = 512, message = "no puede superar los 512 caracteres")
    String comentario
) {

}
