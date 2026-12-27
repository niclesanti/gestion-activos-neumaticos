package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.listener;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.COMENTARIO_ENVIO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_DESTINO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_DESTINO_NOMBRE;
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

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoEnviadoAReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.TipoEventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;

@ExtendWith(MockitoExtension.class)
class ReparacionNeumaticoListenerTest {

    @Mock private EventoNeumaticoRepository repository;
    @InjectMocks private ReparacionNeumaticoListener listener;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("CA7: guarda el envío como el sistema, con servicio, tipo, comentario, fecha y usuario")
    void guardaElEnvio() {
        // El contexto del request que publicó el evento llega propagado al hilo del listener.
        SecurityContextHolder.getContext().setAuthentication(autenticacion(UUID.randomUUID(), NivelAcceso.ROLE_EDITOR));
        when(repository.save(any())).thenAnswer(invocacion -> {
            assertThat(SecurityContextHolder.getContext().getAuthentication()).as("guarda como el sistema").isNull();
            return invocacion.getArgument(0);
        });
        Instant fecha = Instant.parse("2026-12-07T12:00:00Z");

        listener.on(new NeumaticoEnviadoAReparacion(20L, "XYZ-999", SERVICIO_DESTINO_ID, SERVICIO_DESTINO_NOMBRE,
                TipoReparacion.VULCANIZADO, COMENTARIO_ENVIO, "usuario", fecha));

        ArgumentCaptor<EventoNeumatico> guardado = ArgumentCaptor.forClass(EventoNeumatico.class);
        verify(repository).save(guardado.capture());
        assertThat(guardado.getValue()).isInstanceOfSatisfying(EventoEnvioReparacion.class, envio -> {
            assertThat(envio.getTipo()).isEqualTo(TipoEventoNeumatico.ENVIO_REPARACION);
            assertThat(envio.getFecha()).isEqualTo(fecha);
            assertThat(envio.getUsuario()).isEqualTo("usuario");
            assertThat(envio.getComentario()).isEqualTo(COMENTARIO_ENVIO);
            assertThat(envio.getNeumaticoId()).isEqualTo(20L);
            assertThat(envio.getNumeroSerieNeumatico()).isEqualTo("XYZ-999");
            assertThat(envio.getServicioReparacionId()).isEqualTo(SERVICIO_DESTINO_ID);
            assertThat(envio.getNombreServicioReparacion()).isEqualTo(SERVICIO_DESTINO_NOMBRE);
            assertThat(envio.getTipoReparacion()).isEqualTo(TipoReparacion.VULCANIZADO);
        });
    }

}
