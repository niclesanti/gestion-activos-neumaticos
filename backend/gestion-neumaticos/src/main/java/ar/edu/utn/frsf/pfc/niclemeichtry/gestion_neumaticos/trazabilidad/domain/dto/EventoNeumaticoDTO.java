package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto;

import java.time.Instant;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditorDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.TipoEventoNeumatico;

/**
 * Evento del historial de un neumático (HU-33). Plano: cada tipo llena solo los campos que lleva y el resto
 * queda {@code null}. {@code registradoPor} es {@code null} si el usuario guardado no es un identificador
 * válido, y trae solo el id si ya no se puede resolver.
 */
public record EventoNeumaticoDTO(
    TipoEventoNeumatico tipo,
    Instant fecha,
    String comentario,
    String proveedor,
    String unidad,
    String posicion,
    String conductor,
    String centroAlmacenamiento,
    String servicioReparacion,
    TipoReparacion tipoReparacion,
    AuditorDTO registradoPor
) {

}
