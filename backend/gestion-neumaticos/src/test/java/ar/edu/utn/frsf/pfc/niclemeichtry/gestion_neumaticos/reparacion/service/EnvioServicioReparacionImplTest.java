package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_REPARACION_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.ServicioReparacionDestinoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.repository.ServicioReparacionRepository;

@ExtendWith(MockitoExtension.class)
class EnvioServicioReparacionImplTest {

    @Mock private ServicioReparacionRepository servicioRepository;
    @InjectMocks private EnvioServicioReparacionImpl envio;

    @Test
    @DisplayName("CA5: suma un neumático en reparación al servicio bloqueado y devuelve su id y nombre")
    void sumaUnNeumatico() {
        ServicioReparacion servicio = servicioReparacion(servicioReparacionRequest());
        when(servicioRepository.findActivoParaActualizarByPublicId(SERVICIO_REPARACION_PUBLIC_ID))
                .thenReturn(Optional.of(servicio));

        ServicioReparacionDestinoDTO destino = envio.registrarEnvio(SERVICIO_REPARACION_PUBLIC_ID);

        assertThat(servicio.getCantidadNeumaticosEnReparacion()).isOne();
        assertThat(destino).isEqualTo(new ServicioReparacionDestinoDTO(servicio.getId(), servicio.getNombre()));
    }

    @Test
    @DisplayName("servicio inexistente o dado de baja: 404")
    void servicioInexistente() {
        when(servicioRepository.findActivoParaActualizarByPublicId(SERVICIO_REPARACION_PUBLIC_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> envio.registrarEnvio(SERVICIO_REPARACION_PUBLIC_ID))
                .isInstanceOf(EntidadNoEncontradaException.class)
                .hasMessage("El servicio de reparación indicado no existe");
    }

}
