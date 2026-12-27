package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.mapper;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilio;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilioRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilioResponse;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionOpcion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionResponse;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;

/** Prueba la implementación que genera MapStruct (sin contexto de Spring: no tiene dependencias). */
class ServicioReparacionMapperTest {

    private final ServicioReparacionMapper mapper = new ServicioReparacionMapperImpl();

    @Test
    void toEntityCopiaElAltaSinIdsNiDomicilioNiCantidad() {
        ServicioReparacionRequestDTO request = servicioReparacionRequest();

        ServicioReparacion servicio = mapper.toEntity(request);

        assertThat(servicio.getNombre()).isEqualTo(request.nombre());
        assertThat(servicio.getEmail()).isEqualTo(request.email());
        assertThat(servicio.getTelefono()).isEqualTo(request.telefono());
        assertThat(servicio.getId()).isNull();
        assertThat(servicio.getPublicId()).isNull();
        assertThat(servicio.getDomicilioId()).isNull();
        assertThat(servicio.getCantidadNeumaticosEnReparacion()).isZero();
    }

    @Test
    void toListadoDTOCopiaIdentificadorNombreYCarga() {
        ServicioReparacion servicio = servicioReparacion(servicioReparacionRequest());
        servicio.enviarNeumaticoReparacion();

        assertThat(mapper.toListadoDTO(servicio)).isEqualTo(new ServicioReparacionListadoDTO(
                servicio.getPublicId(), servicio.getNombre(), 1));
        assertThat(mapper.toListadoDTO(null)).isNull();
        assertThat(mapper.toListadoDTO(new ServicioReparacion()).nombre()).isNull();
    }

    @Test
    void toOpcionDTOCopiaNombreCargaYDomicilio() {
        ServicioReparacion servicio = servicioReparacion(servicioReparacionRequest());
        servicio.enviarNeumaticoReparacion();
        DomicilioResponseDTO domicilio = domicilioResponse(domicilio(domicilioRequest()));

        assertThat(mapper.toOpcionDTO(servicio, domicilio)).isEqualTo(servicioReparacionOpcion(servicio, domicilio));
        assertThat(mapper.toOpcionDTO(servicio, null).domicilio()).isNull();
        assertThat(mapper.toOpcionDTO(null, null)).isNull();
        assertThat(mapper.toOpcionDTO(new ServicioReparacion(), null))
                .isEqualTo(new ServicioReparacionOpcionDTO(null, null, 0, null));
    }

    @Test
    void toResponseDTOCombinaServicioYDomicilio() {
        ServicioReparacion servicio = servicioReparacion(servicioReparacionRequest());
        servicio.enviarNeumaticoReparacion();
        DomicilioResponseDTO domicilio = domicilioResponse(domicilio(domicilioRequest()));

        assertThat(mapper.toResponseDTO(servicio, domicilio))
                .isEqualTo(servicioReparacionResponse(servicio, domicilio));
        assertThat(mapper.toResponseDTO(servicio, null)).isEqualTo(servicioReparacionResponse(servicio, null));
        assertThat(mapper.toResponseDTO(null, domicilio))
                .isEqualTo(new ServicioReparacionResponseDTO(null, null, null, null, null, domicilio));
    }

    @Test
    void toEntityNormalizaLosTextos() {
        ServicioReparacion servicio = mapper.toEntity(
                new ServicioReparacionRequestDTO("  Serv Test  ", "  XYZ@Mail.COM ", " 3424 555123 ", null));

        assertThat(servicio.getNombre()).isEqualTo("Serv Test");
        assertThat(servicio.getEmail()).isEqualTo("xyz@mail.com");
        assertThat(servicio.getTelefono()).isEqualTo("3424 555123");
    }

    @Test
    void toEntityLosOpcionalesEnBlancoQuedanNulos() {
        ServicioReparacion servicio = mapper.toEntity(new ServicioReparacionRequestDTO("Serv", "  ", "   ", null));

        assertThat(servicio.getEmail()).isNull();
        assertThat(servicio.getTelefono()).isNull();
    }

    @Test
    void unOrigenNuloDaNulo() {
        assertThat(mapper.toEntity(null)).isNull();
        assertThat(mapper.toResponseDTO(null, null)).isNull();
    }

    @Test
    void losCamposNulosQuedanNulos() {
        assertThat(mapper.toEntity(new ServicioReparacionRequestDTO(null, null, null, null)))
                .isEqualTo(new ServicioReparacion());
        assertThat(mapper.toResponseDTO(new ServicioReparacion(), null))
                .isEqualTo(new ServicioReparacionResponseDTO(null, null, null, null, 0, null));
    }

}
