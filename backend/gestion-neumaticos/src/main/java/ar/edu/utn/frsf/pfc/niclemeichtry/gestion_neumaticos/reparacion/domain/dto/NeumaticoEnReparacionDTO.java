package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto;

import java.time.Instant;
import java.util.UUID;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;

/**
 * Fila de la auditoría de un servicio de reparación (HU-37). {@code tipoReparacion} y {@code fechaEnvio} salen
 * del evento de envío del historial y son {@code null} mientras ese evento (asíncrono) no se registró.
 */
public record NeumaticoEnReparacionDTO(
    UUID publicId,
    String numeroSerie,
    String marca,
    String estadoActual,
    TipoReparacion tipoReparacion,
    Instant fechaEnvio
) {

}
