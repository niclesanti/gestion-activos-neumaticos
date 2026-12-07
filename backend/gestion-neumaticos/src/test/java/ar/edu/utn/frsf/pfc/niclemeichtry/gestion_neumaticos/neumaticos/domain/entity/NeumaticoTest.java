package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_ID;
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

}
