package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilio;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilioRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilioResponse;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionOpcion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadDuplicadaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.NeumaticoApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api.EnvioReparacionApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.mapper.ServicioReparacionMapper;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.mapper.ServicioReparacionMapperImpl;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.repository.ServicioReparacionRepository;
import static org.mockito.ArgumentMatchers.eq;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Nested;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.EnsambladorAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException;

@ExtendWith(MockitoExtension.class)
class ServicioReparacionServiceImplTest {

    private static final String USUARIO = UUID.randomUUID().toString();
    private static final String NOMBRE = "Gomería Del Centro";
    private static final Long DOMICILIO_ID = 200L;

    @Mock private EnsambladorAuditoria ensamblador;
    @Mock private ServicioReparacionRepository servicioReparacionRepository;
    @Mock private DomicilioApi domicilioApi;
    @Mock private NeumaticoApi neumaticoApi;
    @Mock private EnvioReparacionApi envioReparacionApi;

    /** Mapper real (generado por MapStruct): el servicio depende de cómo copia los datos. */
    private final ServicioReparacionMapper servicioReparacionMapper = new ServicioReparacionMapperImpl();

    private ServicioReparacionServiceImpl servicio;

    @BeforeEach
    void crearServicio() {
        servicio = new ServicioReparacionServiceImpl(ensamblador, servicioReparacionRepository, servicioReparacionMapper,
                domicilioApi, neumaticoApi, envioReparacionApi);
    }

    /** Simula el INSERT: la base asigna id y publicId. */
    private void guardarAsignandoIds() {
        when(servicioReparacionRepository.saveAndFlush(any(ServicioReparacion.class))).thenAnswer(invocacion -> {
            ServicioReparacion guardado = invocacion.getArgument(0);
            guardado.setId(1L);
            guardado.setPublicId(UUID.randomUUID());
            return guardado;
        });
    }

    private ServicioReparacion servicioGuardado() {
        ArgumentCaptor<ServicioReparacion> guardado = ArgumentCaptor.forClass(ServicioReparacion.class);
        verify(servicioReparacionRepository).saveAndFlush(guardado.capture());
        return guardado.getValue();
    }

    @Test
    @DisplayName("registra el servicio con su domicilio, sin neumáticos en reparación y sin ids internos")
    void altaConDomicilio() {
        ServicioReparacionRequestDTO request = servicioReparacionRequest();
        DomicilioResponseDTO domicilio = domicilioResponse(domicilio(request.domicilio()));
        when(servicioReparacionRepository.existsByNombreIgnoreCase(NOMBRE)).thenReturn(false);
        when(domicilioApi.registrarDomicilio(request.domicilio(), USUARIO)).thenReturn(DOMICILIO_ID);
        when(domicilioApi.buscarDomicilio(DOMICILIO_ID)).thenReturn(Optional.of(domicilio));
        guardarAsignandoIds();

        ServicioReparacionResponseDTO respuesta = servicio.registrarServicioReparacion(request, USUARIO);

        ServicioReparacion guardado = servicioGuardado();
        assertThat(guardado.getNombre()).isEqualTo(NOMBRE);
        assertThat(guardado.getEmail()).isEqualTo("contacto@gomeriacentro.com.ar");
        assertThat(guardado.getTelefono()).isEqualTo("+54 342 455-9876");
        assertThat(guardado.getDomicilioId()).isEqualTo(DOMICILIO_ID);
        assertThat(guardado.getCantidadNeumaticosEnReparacion()).isZero();
        assertThat(respuesta).isEqualTo(new ServicioReparacionResponseDTO(guardado.getPublicId(), NOMBRE,
                "contacto@gomeriacentro.com.ar", "+54 342 455-9876", 0, domicilio));
    }

    @Test
    @DisplayName("sin domicilio no llama a common y responde sin domicilio")
    void altaSinDomicilio() {
        guardarAsignandoIds();

        ServicioReparacionResponseDTO respuesta = servicio.registrarServicioReparacion(
                servicioReparacionRequest("Gomería Sur", null, null, null), USUARIO);

        ServicioReparacion guardado = servicioGuardado();
        assertThat(guardado.getDomicilioId()).isNull();
        assertThat(guardado.getEmail()).isNull();
        assertThat(guardado.getTelefono()).isNull();
        assertThat(respuesta.domicilio()).isNull();
        verifyNoInteractions(domicilioApi);
    }

    @Test
    @DisplayName("recorta los textos, pasa el email a minúsculas y trata el contacto en blanco como ausente")
    void normalizaDatos() {
        guardarAsignandoIds();

        servicio.registrarServicioReparacion(
                servicioReparacionRequest("  Gomería Sur ", "  Ventas@GomeriaSur.COM ", "   ", null), USUARIO);

        ServicioReparacion guardado = servicioGuardado();
        assertThat(guardado.getNombre()).isEqualTo("Gomería Sur");
        assertThat(guardado.getEmail()).isEqualTo("ventas@gomeriasur.com");
        assertThat(guardado.getTelefono()).isNull();
        verify(servicioReparacionRepository).existsByNombreIgnoreCase("Gomería Sur");
    }

    @Test
    @DisplayName("un email vacío equivale a no tenerlo")
    void emailVacio() {
        guardarAsignandoIds();

        servicio.registrarServicioReparacion(servicioReparacionRequest("Gomería Sur", "", " 0342 455-1234 ", null),
                USUARIO);

        ServicioReparacion guardado = servicioGuardado();
        assertThat(guardado.getEmail()).isNull();
        assertThat(guardado.getTelefono()).isEqualTo("0342 455-1234");
    }

    @Test
    @DisplayName("si el domicilio desapareció al releerlo, responde sin domicilio")
    void domicilioNoReleido() {
        ServicioReparacionRequestDTO request = servicioReparacionRequest();
        when(domicilioApi.registrarDomicilio(request.domicilio(), USUARIO)).thenReturn(DOMICILIO_ID);
        when(domicilioApi.buscarDomicilio(DOMICILIO_ID)).thenReturn(Optional.empty());
        guardarAsignandoIds();

        assertThat(servicio.registrarServicioReparacion(request, USUARIO).domicilio()).isNull();
    }

    @Test
    @DisplayName("listarServicios: devuelve los activos ordenados por nombre con su carga, sin contacto")
    void listaLosActivos() {
        ServicioReparacion activo = servicioReparacion(servicioReparacionRequest());
        activo.enviarNeumaticoReparacion();
        when(servicioReparacionRepository.findAllByDeletedAtIsNullOrderByNombreAsc()).thenReturn(List.of(activo));

        assertThat(servicio.listarServicios()).containsExactly(
                new ServicioReparacionListadoDTO(activo.getPublicId(), activo.getNombre(), 1));
    }

    @Test
    @DisplayName("listarServicios: sin servicios activos devuelve una lista vacía")
    void listaVacia() {
        when(servicioReparacionRepository.findAllByDeletedAtIsNullOrderByNombreAsc()).thenReturn(List.of());

        assertThat(servicio.listarServicios()).isEmpty();
    }

    @Test
    @DisplayName("paginado: orden fijo (nombre e id) aunque se pida otro, con carga y domicilio por lote")
    void listaServiciosPaginados() {
        ServicioReparacion conDomicilio = servicioReparacion(servicioReparacionRequest());
        DomicilioResponseDTO domicilio = domicilioResponse(domicilio(domicilioRequest()));
        PageRequest ordenado = PageRequest.of(1, 10, Sort.by("nombre", "id"));
        when(servicioReparacionRepository.findByDeletedAtIsNull(ordenado))
                .thenReturn(new PageImpl<>(List.of(conDomicilio), ordenado, 11));
        when(domicilioApi.buscarDomicilios(List.of(DOMICILIO_ID))).thenReturn(Map.of(DOMICILIO_ID, domicilio));

        Page<ServicioReparacionOpcionDTO> pagina = servicio.listarServiciosPaginados(
                PageRequest.of(1, 10, Sort.by("cantidadNeumaticosEnReparacion").descending()));

        assertThat(pagina.getContent()).containsExactly(servicioReparacionOpcion(conDomicilio, domicilio));
        assertThat(pagina.getTotalElements()).isEqualTo(11);
    }

    @Test
    @DisplayName("paginado: el servicio sin domicilio sale sin él y no se pide ningún id nulo")
    void listaServiciosPaginadosSinDomicilio() {
        ServicioReparacion sinDomicilio = servicioReparacion(
                servicioReparacionRequest(NOMBRE, null, null, null));
        PageRequest ordenado = PageRequest.of(0, 10, Sort.by("nombre", "id"));
        when(servicioReparacionRepository.findByDeletedAtIsNull(ordenado))
                .thenReturn(new PageImpl<>(List.of(sinDomicilio), ordenado, 1));
        when(domicilioApi.buscarDomicilios(List.of())).thenReturn(Map.of());

        assertThat(servicio.listarServiciosPaginados(PageRequest.of(0, 10)).getContent())
                .containsExactly(servicioReparacionOpcion(sinDomicilio, null));
    }

    @Test
    @DisplayName("un nombre ya registrado se rechaza sin crear domicilio ni guardar")
    void nombreDuplicado() {
        when(servicioReparacionRepository.existsByNombreIgnoreCase(NOMBRE)).thenReturn(true);

        assertThatThrownBy(() -> servicio.registrarServicioReparacion(servicioReparacionRequest(), USUARIO))
                .isInstanceOf(EntidadDuplicadaException.class)
                .hasMessage("Ya existe un servicio de reparación con el nombre Gomería Del Centro");

        verifyNoInteractions(domicilioApi);
        verify(servicioReparacionRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("una provincia inexistente del domicilio corta el alta sin guardar el servicio")
    void provinciaInexistente() {
        DomicilioRequestDTO domicilio = domicilioRequest();
        when(domicilioApi.registrarDomicilio(domicilio, USUARIO))
                .thenThrow(new EntidadNoEncontradaException("La provincia indicada no existe"));

        assertThatThrownBy(() -> servicio.registrarServicioReparacion(
                servicioReparacionRequest("Gomería Sur", null, null, domicilio), USUARIO))
                .isInstanceOf(EntidadNoEncontradaException.class);

        verify(servicioReparacionRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("un duplicado concurrente que frena el índice único también responde como duplicado")
    void duplicadoConcurrente() {
        when(servicioReparacionRepository.saveAndFlush(any(ServicioReparacion.class)))
                .thenThrow(new DataIntegrityViolationException("uk_servicios_reparacion_nombre"));

        assertThatThrownBy(() -> servicio.registrarServicioReparacion(
                servicioReparacionRequest("Gomería Sur", null, null, null), USUARIO))
                .isInstanceOf(EntidadDuplicadaException.class)
                .hasCauseInstanceOf(DataIntegrityViolationException.class);
    }


    @Nested
    @DisplayName("listarAuditoria")
    class ListarAuditoria {

        @Test
        @DisplayName("aplica los filtros y ensambla la página de fichas")
        void ensamblaLaPagina() {
            Page<ServicioReparacion> pagina = new PageImpl<>(List.of(new ServicioReparacion()));
            Page<RegistroAuditoriaDTO> esperado = new PageImpl<>(List.of());
            when(servicioReparacionRepository.findAll(ArgumentMatchers.<Specification<ServicioReparacion>>any(), any(Pageable.class))).thenReturn(pagina);
            when(ensamblador.ensamblar(eq(pagina), any(), any())).thenReturn(esperado);

            Page<RegistroAuditoriaDTO> resultado = servicio.listarAuditoria(
                    new FiltroAuditoria("abc", FiltroAuditoria.EstadoFiltro.ACTIVOS, LocalDate.of(2026, 1, 1),
                            LocalDate.of(2026, 12, 31)),
                    PageRequest.of(0, 20, Sort.by("updatedAt")));

            assertThat(resultado).isSameAs(esperado);
        }

        @Test
        @DisplayName("rechaza ordenar por un campo que no es de auditoría")
        void rechazaOrdenNoPermitido() {
            FiltroAuditoria sinFiltros = new FiltroAuditoria(null, null, null, null);
            PageRequest ordenInvalido = PageRequest.of(0, 20, Sort.by("clave"));

            assertThatThrownBy(() -> servicio.listarAuditoria(sinFiltros, ordenInvalido))
                    .isInstanceOf(ParametroInvalidoException.class);
            verifyNoInteractions(ensamblador);
        }
    }

}
