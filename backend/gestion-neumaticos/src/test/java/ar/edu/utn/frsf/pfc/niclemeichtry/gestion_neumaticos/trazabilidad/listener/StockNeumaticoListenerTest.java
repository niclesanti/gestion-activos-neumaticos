package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.listener;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_NOMBRE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.autenticacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoIngresadoAStock;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoStock;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.TipoEventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;

@ExtendWith(MockitoExtension.class)
class StockNeumaticoListenerTest {

    @Mock private EventoNeumaticoRepository repository;
    @InjectMocks private StockNeumaticoListener listener;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("CA6: guarda el evento de stock como el sistema, con centro de destino, fecha y usuario")
    void guardaElIngreso() {
        // El contexto del request que publicó el evento llega propagado al hilo del listener.
        SecurityContextHolder.getContext().setAuthentication(autenticacion(UUID.randomUUID(), NivelAcceso.ROLE_EDITOR));
        when(repository.save(any())).thenAnswer(invocacion -> {
            assertThat(SecurityContextHolder.getContext().getAuthentication()).as("guarda como el sistema").isNull();
            return invocacion.getArgument(0);
        });
        Instant fecha = Instant.parse("2026-12-06T12:00:00Z");

        listener.on(new NeumaticoIngresadoAStock(20L, "XYZ-999", CENTRO_DESTINO_ID, CENTRO_DESTINO_NOMBRE, "usuario",
                fecha));

        ArgumentCaptor<EventoNeumatico> guardado = ArgumentCaptor.forClass(EventoNeumatico.class);
        verify(repository).save(guardado.capture());
        assertThat(guardado.getValue()).isInstanceOfSatisfying(EventoStock.class, stock -> {
            assertThat(stock.getTipo()).isEqualTo(TipoEventoNeumatico.ENVIO_STOCK);
            assertThat(stock.getFecha()).isEqualTo(fecha);
            assertThat(stock.getUsuario()).isEqualTo("usuario");
            assertThat(stock.getNeumaticoId()).isEqualTo(20L);
            assertThat(stock.getNumeroSerieNeumatico()).isEqualTo("XYZ-999");
            assertThat(stock.getCentroAlmacenamientoId()).isEqualTo(CENTRO_DESTINO_ID);
            assertThat(stock.getNombreCentroAlmacenamiento()).isEqualTo(CENTRO_DESTINO_NOMBRE);
        });
    }

}
