package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event;

import java.time.Instant;

/**
 * Un neumático fue enviado a un servicio de reparación (HU-36): se publica dentro de la transacción del envío
 * y se entrega a los listeners recién después del commit.
 *
 * @param neumaticoId     id interno del neumático.
 * @param numeroSerie     número de serie (puede ser null).
 * @param servicioId      id interno del servicio de destino.
 * @param nombreServicio  nombre del servicio de destino en ese momento.
 * @param tipoReparacion  tipo de reparación solicitada.
 * @param comentario      comentario del envío (puede ser null).
 * @param usuario         identificador público del usuario que registró el envío.
 * @param fecha           instante del envío.
 */
public record NeumaticoEnviadoAReparacion(
        Long neumaticoId,
        String numeroSerie,
        Long servicioId,
        String nombreServicio,
        TipoReparacion tipoReparacion,
        String comentario,
        String usuario,
        Instant fecha) {

}
