package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.listener;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoIngresadoAStock;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.ComoSistema;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoStock;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Registra en el historial el ingreso de un neumático a un centro de almacenamiento (HU-39).
 *
 * <p>Igual que {@link MontajeNeumaticoListener}: asíncrono, después del commit y como el sistema
 * ({@code gn_app}, el único rol que inserta en trazabilidad).
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class StockNeumaticoListener {

    private final EventoNeumaticoRepository eventoNeumaticoRepository;

    @Async
    @TransactionalEventListener
    public void on(NeumaticoIngresadoAStock evento) {
        EventoStock stock = EventoStock.builder()
                .fecha(evento.fecha())
                .usuario(evento.usuario())
                .neumaticoId(evento.neumaticoId())
                .numeroSerieNeumatico(evento.numeroSerie())
                .centroAlmacenamientoId(evento.centroId())
                .nombreCentroAlmacenamiento(evento.nombreCentro())
                .build();
        log.debug("Registrando evento de stock del neumático {}", evento.neumaticoId());
        ComoSistema.ejecutar(() -> eventoNeumaticoRepository.save(stock));
        log.info("Evento de stock registrado para el neumático {} (centro {})", evento.neumaticoId(),
                evento.centroId());
    }

}
