package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;

public interface HistorialNeumaticoService {

    /**
     * Página del historial de un neumático, del evento más reciente al más antiguo (fecha e id descendentes).
     * Solo se toman la página y el tamaño del {@code pageable}; su orden se ignora.
     *
     * @param publicId identificador público del neumático.
     * @param pageable página y tamaño pedidos.
     * @return la página de eventos, cada uno con quien lo registró.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si el neumático no existe o tiene baja lógica.
     */
    Page<EventoNeumaticoDTO> listarEventos(UUID publicId, Pageable pageable);

}
