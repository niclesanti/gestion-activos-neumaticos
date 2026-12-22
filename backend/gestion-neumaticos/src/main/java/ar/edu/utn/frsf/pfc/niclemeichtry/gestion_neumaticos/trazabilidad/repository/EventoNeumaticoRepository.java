package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;

public interface EventoNeumaticoRepository extends JpaRepository<EventoNeumatico, Long> {

    /** Página del historial de un neumático; el orden lo fija el servicio, no el cliente. */
    Page<EventoNeumatico> findByNeumaticoId(Long neumaticoId, Pageable pageable);

    /** Envíos de esos neumáticos al servicio, del más viejo al más nuevo (desempate por id). */
    @Query("SELECT e FROM EventoEnvioReparacion e WHERE e.servicioReparacionId = :servicioId "
            + "AND e.neumaticoId IN :neumaticoIds ORDER BY e.fecha ASC, e.id ASC")
    List<EventoEnvioReparacion> findEnviosAServicio(Long servicioId, Collection<Long> neumaticoIds);

}
