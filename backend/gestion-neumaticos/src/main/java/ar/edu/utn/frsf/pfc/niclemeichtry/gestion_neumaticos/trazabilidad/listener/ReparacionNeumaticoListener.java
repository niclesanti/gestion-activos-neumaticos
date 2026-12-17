package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.listener;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoEnviadoAReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.ComoSistema;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Registra en el historial el envío de un neumático a un servicio de reparación (HU-36).
 *
 * <p>Igual que {@link StockNeumaticoListener}: asíncrono, después del commit y como el sistema
 * ({@code gn_app}, el único rol que inserta en trazabilidad).
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ReparacionNeumaticoListener {

    private final EventoNeumaticoRepository eventoNeumaticoRepository;

    @Async
    @TransactionalEventListener
    public void on(NeumaticoEnviadoAReparacion evento) {
        EventoEnvioReparacion envio = EventoEnvioReparacion.builder()
                .fecha(evento.fecha())
                .usuario(evento.usuario())
                .comentario(evento.comentario())
                .neumaticoId(evento.neumaticoId())
                .numeroSerieNeumatico(evento.numeroSerie())
                .servicioReparacionId(evento.servicioId())
                .nombreServicioReparacion(evento.nombreServicio())
                .tipoReparacion(evento.tipoReparacion())
                .build();
        log.debug("Registrando evento de envío a reparación del neumático {}", evento.neumaticoId());
        ComoSistema.ejecutar(() -> eventoNeumaticoRepository.save(envio));
        log.info("Evento de envío a reparación registrado para el neumático {} (servicio {}, tipo {})",
                evento.neumaticoId(), evento.servicioId(), evento.tipoReparacion());
    }

}
