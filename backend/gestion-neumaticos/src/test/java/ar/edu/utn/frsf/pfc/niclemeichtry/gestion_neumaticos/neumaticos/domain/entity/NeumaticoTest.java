package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_DESTINO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoEn;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class NeumaticoTest {

    @ParameterizedTest
    @EnumSource(value = SituacionOperativa.class, names = { "EN_ESPERA", "EN_STOCK" })
    @DisplayName("ingresarAStock: queda en stock en el centro, fuera de espera y sin slot ni servicio")
    void ingresaAStock(SituacionOperativa situacion) {
        Neumatico neumatico = neumaticoEn(situacion);

        neumatico.ingresarAStock(CENTRO_DESTINO_ID);

        assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_STOCK);
        assertThat(neumatico.getEnEspera()).isFalse();
        assertThat(neumatico.getCentroAlmacenamientoId()).isEqualTo(CENTRO_DESTINO_ID);
        assertThat(neumatico.getSlotMontadoId()).isNull();
        assertThat(neumatico.getServicioReparacionId()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = SituacionOperativa.class, names = { "EN_ESPERA", "EN_STOCK" })
    @DisplayName("enviarAReparacion: queda en reparación en el servicio, sin centro ni slot, con el estado técnico y los recapados intactos")
    void enviaAReparacion(SituacionOperativa situacion) {
        Neumatico neumatico = neumaticoEn(situacion);
        EstadoNeumatico estado = neumatico.getEstadoActual();
        Integer recapados = neumatico.getCantidadRecapados();

        neumatico.enviarAReparacion(SERVICIO_DESTINO_ID);

        assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_REPARACION);
        assertThat(neumatico.getEnEspera()).isFalse();
        assertThat(neumatico.getServicioReparacionId()).isEqualTo(SERVICIO_DESTINO_ID);
        assertThat(neumatico.getCentroAlmacenamientoId()).isNull();
        assertThat(neumatico.getSlotMontadoId()).isNull();
        assertThat(neumatico.getEstadoActual()).isEqualTo(estado);
        assertThat(neumatico.getCantidadRecapados()).isEqualTo(recapados);
    }

}
