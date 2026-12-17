package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api;

import java.util.UUID;

/**
 * Puerto de los servicios de reparación que consume {@code neumaticos} y que implementa {@code reparacion}:
 * el envío suma el neumático al servicio en la misma transacción sin que neumáticos dependa de reparación
 * (que ya depende de esta API: sería un ciclo).
 */
public interface EnvioServicioReparacion {

    /**
     * Registra un neumático más en reparación en el servicio activo con ese identificador público. Bloquea
     * la fila del servicio hasta el fin de la transacción: dos envíos simultáneos no pierden un incremento.
     *
     * @param servicioPublicId identificador público del servicio de destino.
     * @return el servicio de destino.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si el servicio no existe o está dado de baja.
     */
    ServicioReparacionDestinoDTO registrarEnvio(UUID servicioPublicId);

}
