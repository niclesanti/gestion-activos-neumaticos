package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event;

import java.time.Instant;

/**
 * Un neumático ingresó al stock de un centro de almacenamiento (HU-39), venga de donde venga: se publica dentro
 * de la transacción del ingreso y se entrega a los listeners recién después del commit.
 *
 * @param neumaticoId  id interno del neumático.
 * @param numeroSerie  número de serie (puede ser null).
 * @param centroId     id interno del centro de destino.
 * @param nombreCentro nombre del centro de destino en ese momento.
 * @param usuario      identificador público del usuario que registró el ingreso.
 * @param fecha        instante del ingreso.
 */
public record NeumaticoIngresadoAStock(
        Long neumaticoId,
        String numeroSerie,
        Long centroId,
        String nombreCentro,
        String usuario,
        Instant fecha) {

}
