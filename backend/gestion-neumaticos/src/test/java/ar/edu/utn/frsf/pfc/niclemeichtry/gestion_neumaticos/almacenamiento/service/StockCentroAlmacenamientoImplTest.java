package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_ALMACENAMIENTO_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.centroAlmacenamiento;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.centroAlmacenamientoRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.entity.CentroAlmacenamiento;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.repository.CentroAlmacenamientoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.OperacionNoPermitidaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.CentroStockDTO;

@ExtendWith(MockitoExtension.class)
class StockCentroAlmacenamientoImplTest {

    @Mock private CentroAlmacenamientoRepository centroRepository;
    @InjectMocks private StockCentroAlmacenamientoImpl stock;

    @Test
    @DisplayName("resuelve el id interno por publicId, o vacío si no existe")
    void idPorPublicId() {
        when(centroRepository.findByPublicId(CENTRO_ALMACENAMIENTO_PUBLIC_ID))
                .thenReturn(Optional.of(centroAlmacenamiento(centroAlmacenamientoRequest())));

        assertThat(stock.buscarIdPorPublicId(CENTRO_ALMACENAMIENTO_PUBLIC_ID)).contains(1L);
    }

    @Test
    @DisplayName("nombres por lote en una consulta; un lote vacío no consulta")
    void nombresPorLote() {
        when(centroRepository.findAllByIdIn(List.of(1L)))
                .thenReturn(List.of(centroAlmacenamiento(centroAlmacenamientoRequest())));

        assertThat(stock.buscarNombresPorIds(List.of(1L))).containsExactlyEntriesOf(java.util.Map.of(1L,
                "Depósito Central"));
        assertThat(new StockCentroAlmacenamientoImpl(centroRepository).buscarNombresPorIds(List.of())).isEmpty();
    }

    @Test
    @DisplayName("CA6: retirar un neumático descuenta uno del stock del centro bloqueado")
    void retira() {
        CentroAlmacenamiento centro = centroAlmacenamiento(centroAlmacenamientoRequest());
        centro.agregarNeumaticoStock();
        centro.agregarNeumaticoStock();
        when(centroRepository.findParaActualizarById(1L)).thenReturn(Optional.of(centro));

        stock.retirarNeumatico(1L);

        assertThat(centro.getCantidadNeumaticosEnStock()).isEqualTo(1);
    }

    @Test
    @DisplayName("un centro inexistente responde 404 y uno sin stock no queda negativo")
    void errores() {
        when(centroRepository.findParaActualizarById(9L)).thenReturn(Optional.empty());
        when(centroRepository.findParaActualizarById(1L))
                .thenReturn(Optional.of(centroAlmacenamiento(centroAlmacenamientoRequest())));

        assertThatThrownBy(() -> stock.retirarNeumatico(9L)).isInstanceOf(EntidadNoEncontradaException.class);
        assertThatThrownBy(() -> stock.retirarNeumatico(1L)).isInstanceOf(OperacionNoPermitidaException.class);
    }

    private CentroAlmacenamiento centro(Long id, int stock) {
        CentroAlmacenamiento centro = centroAlmacenamiento(centroAlmacenamientoRequest());
        centro.setId(id);
        for (int i = 0; i < stock; i++) {
            centro.agregarNeumaticoStock();
        }
        return centro;
    }

    @Test
    @DisplayName("CA5: ingresar sin origen suma uno al destino y devuelve su id y nombre")
    void ingresaSinOrigen() {
        CentroAlmacenamiento destino = centro(20L, 2);
        when(centroRepository.findParaActualizarById(20L)).thenReturn(Optional.of(destino));

        CentroStockDTO resultado = stock.ingresarNeumatico(20L, null);

        assertThat(destino.getCantidadNeumaticosEnStock()).isEqualTo(3);
        assertThat(resultado).isEqualTo(new CentroStockDTO(20L, "Depósito Central"));
    }

    @Test
    @DisplayName("CA8: trasladar resta uno al origen y suma uno al destino, bloqueando primero el de menor id")
    void trasladaEntreCentros() {
        CentroAlmacenamiento origen = centro(30L, 1);
        CentroAlmacenamiento destino = centro(20L, 0);
        when(centroRepository.findParaActualizarById(30L)).thenReturn(Optional.of(origen));
        when(centroRepository.findParaActualizarById(20L)).thenReturn(Optional.of(destino));

        stock.ingresarNeumatico(20L, 30L);

        assertThat(origen.getCantidadNeumaticosEnStock()).isZero();
        assertThat(destino.getCantidadNeumaticosEnStock()).isEqualTo(1);
        InOrder orden = inOrder(centroRepository);
        orden.verify(centroRepository).findParaActualizarById(20L);
        orden.verify(centroRepository).findParaActualizarById(30L);
    }

    @Test
    @DisplayName("el orden de bloqueo es por id aunque el origen tenga el id menor")
    void bloqueaPorIdAscendente() {
        CentroAlmacenamiento origen = centro(5L, 1);
        CentroAlmacenamiento destino = centro(20L, 0);
        when(centroRepository.findParaActualizarById(5L)).thenReturn(Optional.of(origen));
        when(centroRepository.findParaActualizarById(20L)).thenReturn(Optional.of(destino));

        stock.ingresarNeumatico(20L, 5L);

        InOrder orden = inOrder(centroRepository);
        orden.verify(centroRepository).findParaActualizarById(5L);
        orden.verify(centroRepository).findParaActualizarById(20L);
    }

    @Test
    @DisplayName("destino u origen inexistentes: 404; destino con baja lógica: 404 sin sumar")
    void ingresoRechazado() {
        CentroAlmacenamiento conBaja = centro(20L, 0);
        conBaja.darDeBaja(java.util.UUID.randomUUID(), java.time.Instant.now());
        when(centroRepository.findParaActualizarById(9L)).thenReturn(Optional.empty());
        when(centroRepository.findParaActualizarById(20L)).thenReturn(Optional.of(conBaja));

        assertThatThrownBy(() -> stock.ingresarNeumatico(9L, null)).isInstanceOf(EntidadNoEncontradaException.class);
        assertThatThrownBy(() -> stock.ingresarNeumatico(20L, 9L)).isInstanceOf(EntidadNoEncontradaException.class);
        assertThatThrownBy(() -> stock.ingresarNeumatico(20L, null)).isInstanceOf(EntidadNoEncontradaException.class);
        assertThat(conBaja.getCantidadNeumaticosEnStock()).isZero();
    }

    @Test
    @DisplayName("un origen sin stock no queda negativo: 409/rechazo y el destino no suma")
    void origenSinStock() {
        CentroAlmacenamiento origen = centro(30L, 0);
        CentroAlmacenamiento destino = centro(20L, 0);
        when(centroRepository.findParaActualizarById(30L)).thenReturn(Optional.of(origen));
        when(centroRepository.findParaActualizarById(20L)).thenReturn(Optional.of(destino));

        assertThatThrownBy(() -> stock.ingresarNeumatico(20L, 30L)).isInstanceOf(OperacionNoPermitidaException.class);

        assertThat(destino.getCantidadNeumaticosEnStock()).isZero();
    }

    @Test
    @DisplayName("un lote vacío no consulta la base")
    void loteVacioSinConsulta() {
        assertThat(stock.buscarNombresPorIds(List.of())).isEmpty();

        verifyNoInteractions(centroRepository);
    }

}
