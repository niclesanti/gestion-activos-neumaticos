package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto del stock de los centros de almacenamiento que consume {@code neumaticos} y que implementa
 * {@code almacenamiento}: así el montaje descuenta el stock en la misma transacción sin que neumáticos
 * dependa de almacenamiento (que ya depende de esta API: sería un ciclo).
 */
public interface StockCentroAlmacenamiento {

    /**
     * Id interno del centro con ese identificador público (para filtrar neumáticos por centro).
     *
     * @return el id, o vacío si el centro no existe.
     */
    Optional<Long> buscarIdPorPublicId(UUID publicId);

    /**
     * Nombres de los centros por lote de ids internos, en una sola consulta. Los ids inexistentes no figuran.
     */
    Map<Long, String> buscarNombresPorIds(Collection<Long> ids);

    /**
     * Descuenta un neumático del stock del centro (salió para montarse).
     *
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si el centro no existe.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.OperacionNoPermitidaException
     *         si el centro no tiene stock.
     */
    void retirarNeumatico(Long centroId);

    /**
     * Suma un neumático al stock del centro de destino y, si venía de otro centro, lo resta del de origen, en la
     * misma transacción. Bloquea los centros en orden de id ascendente para que dos traslados cruzados no se
     * traben entre sí.
     *
     * @param destinoId id interno del centro de destino.
     * @param origenId  id interno del centro de origen (null si no venía de ninguno).
     * @return el centro de destino.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si el destino o el origen no existen, o el destino está dado de baja.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.OperacionNoPermitidaException
     *         si el origen no tiene stock.
     */
    CentroStockDTO ingresarNeumatico(Long destinoId, Long origenId);

}
