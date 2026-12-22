package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api;

import java.util.Collection;
import java.util.Map;

public interface EnvioReparacionApi {

    /**
     * Último envío a reparación de cada neumático al servicio, en una sola consulta. Los neumáticos sin evento
     * registrado (el historial se escribe de forma asíncrona) no figuran en el resultado.
     *
     * @param servicioId  id interno del servicio de reparación.
     * @param neumaticoIds ids internos de los neumáticos.
     * @return mapa id interno del neumático a su último envío.
     */
    Map<Long, EnvioReparacionResumenDTO> ultimosEnvios(Long servicioId, Collection<Long> neumaticoIds);

}
