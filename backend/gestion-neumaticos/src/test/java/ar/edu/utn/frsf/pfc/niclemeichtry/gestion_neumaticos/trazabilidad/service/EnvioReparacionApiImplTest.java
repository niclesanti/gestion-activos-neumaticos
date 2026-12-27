package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.envioReparacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api.EnvioReparacionResumenDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;

@ExtendWith(MockitoExtension.class)
class EnvioReparacionApiImplTest {

    private static final Instant ANTES = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant DESPUES = Instant.parse("2026-12-10T10:00:00Z");

    @Mock private EventoNeumaticoRepository eventoNeumaticoRepository;
    @InjectMocks private EnvioReparacionApiImpl api;

    private static EventoEnvioReparacion envio(Long neumaticoId, TipoReparacion tipo, Instant fecha) {
        return EventoEnvioReparacion.builder().neumaticoId(neumaticoId).tipoReparacion(tipo).fecha(fecha)
                .servicioReparacionId(9L).build();
    }

    @Test
    @DisplayName("devuelve el último envío de cada neumático: si fue enviado dos veces gana el más nuevo")
    void ultimoEnvioPorNeumatico() {
        when(eventoNeumaticoRepository.findEnviosAServicio(9L, List.of(10L, 11L))).thenReturn(List.of(
                envio(10L, TipoReparacion.HOMBROS, ANTES),
                envio(11L, TipoReparacion.OTROS, ANTES),
                envio(10L, TipoReparacion.RECAPADO, DESPUES)));

        Map<Long, EnvioReparacionResumenDTO> envios = api.ultimosEnvios(9L, List.of(10L, 11L));

        assertThat(envios).containsOnlyKeys(10L, 11L);
        assertThat(envios.get(10L)).isEqualTo(envioReparacion(TipoReparacion.RECAPADO, DESPUES));
        assertThat(envios.get(11L)).isEqualTo(envioReparacion(TipoReparacion.OTROS, ANTES));
    }

    @Test
    @DisplayName("un neumático sin evento registrado no figura en el resultado")
    void sinEvento() {
        when(eventoNeumaticoRepository.findEnviosAServicio(9L, List.of(10L))).thenReturn(List.of());

        assertThat(api.ultimosEnvios(9L, List.of(10L))).isEmpty();
    }

    @Test
    @DisplayName("sin ids no consulta la base")
    void sinIds() {
        assertThat(api.ultimosEnvios(9L, List.of())).isEmpty();

        verifyNoInteractions(eventoNeumaticoRepository);
    }
}
