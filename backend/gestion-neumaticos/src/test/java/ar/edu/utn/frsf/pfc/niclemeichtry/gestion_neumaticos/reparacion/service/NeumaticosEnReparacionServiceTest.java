package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_REPARACION_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.envioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoEnServicio;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.EnsambladorAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.NeumaticoApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.NeumaticoEnServicioDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.NeumaticoEnReparacionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.mapper.ServicioReparacionMapperImpl;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.repository.ServicioReparacionRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api.EnvioReparacionApi;

/** Auditoría de los neumáticos en reparación de un servicio (HU-37): orquestación de neumáticos y trazabilidad. */
@ExtendWith(MockitoExtension.class)
class NeumaticosEnReparacionServiceTest {

    private static final Long SERVICIO_ID = 1L;
    private static final Instant LUNES = Instant.parse("2026-12-14T10:00:00Z");
    private static final Instant MARTES = Instant.parse("2026-12-15T10:00:00Z");
    private static final Instant MIERCOLES = Instant.parse("2026-12-16T10:00:00Z");

    @Mock private EnsambladorAuditoria ensamblador;
    @Mock private ServicioReparacionRepository servicioReparacionRepository;
    @Mock private DomicilioApi domicilioApi;
    @Mock private NeumaticoApi neumaticoApi;
    @Mock private EnvioReparacionApi envioReparacionApi;

    private ServicioReparacionServiceImpl servicio() {
        return new ServicioReparacionServiceImpl(ensamblador, servicioReparacionRepository,
                new ServicioReparacionMapperImpl(), domicilioApi, neumaticoApi, envioReparacionApi);
    }

    private void servicioActivo() {
        when(servicioReparacionRepository.findByPublicIdAndDeletedAtIsNull(SERVICIO_REPARACION_PUBLIC_ID))
                .thenReturn(Optional.of(servicioReparacion(servicioReparacionRequest())));
    }

    private Pageable pageableEnviadoANeumaticos() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(neumaticoApi).buscarEnReparacion(eq(SERVICIO_ID), pageable.capture());
        return pageable.getValue();
    }

    /** Tres neumáticos del servicio: 10 enviado el martes, 11 sin evento y 12 enviado el lunes. */
    private void tresNeumaticos() {
        List<NeumaticoEnServicioDTO> neumaticos = List.of(neumaticoEnServicio(10L, "A-1"),
                neumaticoEnServicio(11L, "A-2"), neumaticoEnServicio(12L, "A-3"));
        when(neumaticoApi.buscarEnReparacion(eq(SERVICIO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(neumaticos));
        when(envioReparacionApi.ultimosEnvios(SERVICIO_ID, List.of(10L, 11L, 12L))).thenReturn(Map.of(
                10L, envioReparacion(TipoReparacion.RECAPADO, MARTES),
                12L, envioReparacion(TipoReparacion.HOMBROS, LUNES)));
    }

    private static List<String> series(Page<NeumaticoEnReparacionDTO> pagina) {
        return pagina.getContent().stream().map(NeumaticoEnReparacionDTO::numeroSerie).toList();
    }

    @Test
    @DisplayName("por defecto ordena por serie ascendente en la base y arma cada fila con su último envío")
    void porDefectoOrdenaPorSerie() {
        servicioActivo();
        when(neumaticoApi.buscarEnReparacion(eq(SERVICIO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(neumaticoEnServicio(10L, "A-1"), neumaticoEnServicio(11L, "A-2")),
                        PageRequest.of(0, 10), 2));
        when(envioReparacionApi.ultimosEnvios(SERVICIO_ID, List.of(10L, 11L)))
                .thenReturn(Map.of(10L, envioReparacion(TipoReparacion.RECAPADO, MARTES)));

        Page<NeumaticoEnReparacionDTO> pagina = servicio()
                .listarNeumaticosEnReparacion(SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(0, 10));

        assertThat(pageableEnviadoANeumaticos().getSort())
                .isEqualTo(Sort.by(Sort.Order.asc("numeroSerie"), Sort.Order.asc("publicId")));
        assertThat(pagina.getTotalElements()).isEqualTo(2);
        assertThat(pagina.getContent().get(0)).isEqualTo(new NeumaticoEnReparacionDTO(
                neumaticoEnServicio(10L, "A-1").publicId(), "A-1", "Fate", "NUEVO_USADO", TipoReparacion.RECAPADO,
                MARTES));
        // Envío sin evento todavía: se lista con tipo y fecha vacíos.
        assertThat(pagina.getContent().get(1).tipoReparacion()).isNull();
        assertThat(pagina.getContent().get(1).fechaEnvio()).isNull();
    }

    @Test
    @DisplayName("sort=numeroSerie,desc se aplica en la base, con desempate por publicId, y respeta la página pedida")
    void serieDescendente() {
        servicioActivo();
        when(neumaticoApi.buscarEnReparacion(eq(SERVICIO_ID), any(Pageable.class))).thenReturn(Page.empty());

        servicio().listarNeumaticosEnReparacion(SERVICIO_REPARACION_PUBLIC_ID,
                PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "numeroSerie")));

        Pageable usado = pageableEnviadoANeumaticos();
        assertThat(usado.getSort()).isEqualTo(Sort.by(Sort.Order.desc("numeroSerie"), Sort.Order.asc("publicId")));
        assertThat(usado.getPageNumber()).isEqualTo(2);
        assertThat(usado.getPageSize()).isEqualTo(5);
    }

    @Test
    @DisplayName("sort=fechaEnvio,asc: trae todos, ordena por fecha con los sin evento al final y pagina en memoria")
    void fechaAscendente() {
        servicioActivo();
        tresNeumaticos();

        Page<NeumaticoEnReparacionDTO> pagina = servicio().listarNeumaticosEnReparacion(
                SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(0, 10, Sort.by("fechaEnvio")));

        assertThat(series(pagina)).containsExactly("A-3", "A-1", "A-2");
        assertThat(pagina.getTotalElements()).isEqualTo(3);
        assertThat(pageableEnviadoANeumaticos().isPaged()).isFalse();
    }

    @Test
    @DisplayName("sort=fechaEnvio,desc: lo más reciente primero y los sin evento siguen al final")
    void fechaDescendente() {
        servicioActivo();
        tresNeumaticos();

        Page<NeumaticoEnReparacionDTO> pagina = servicio().listarNeumaticosEnReparacion(
                SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaEnvio")));

        assertThat(series(pagina)).containsExactly("A-1", "A-3", "A-2");
    }

    @Test
    @DisplayName("por fecha, las páginas son consecutivas sin repetir, con el total completo; una página de más queda vacía")
    void fechaPagina() {
        servicioActivo();
        tresNeumaticos();

        Page<NeumaticoEnReparacionDTO> segunda = servicio().listarNeumaticosEnReparacion(
                SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(1, 2, Sort.by("fechaEnvio")));

        assertThat(series(segunda)).containsExactly("A-2");
        assertThat(segunda.getTotalElements()).isEqualTo(3);
        assertThat(segunda.getTotalPages()).isEqualTo(2);

        Page<NeumaticoEnReparacionDTO> fuera = servicio().listarNeumaticosEnReparacion(
                SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(5, 2, Sort.by("fechaEnvio")));

        assertThat(fuera.getContent()).isEmpty();
        assertThat(fuera.getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("con la misma fecha queda el orden por serie (desempate estable)")
    void fechaIgualDesempataPorSerie() {
        servicioActivo();
        when(neumaticoApi.buscarEnReparacion(eq(SERVICIO_ID), any(Pageable.class))).thenReturn(new PageImpl<>(
                List.of(neumaticoEnServicio(10L, "A-1"), neumaticoEnServicio(11L, "A-2"))));
        when(envioReparacionApi.ultimosEnvios(SERVICIO_ID, List.of(10L, 11L))).thenReturn(Map.of(
                10L, envioReparacion(TipoReparacion.OTROS, MIERCOLES),
                11L, envioReparacion(TipoReparacion.OTROS, MIERCOLES)));

        Page<NeumaticoEnReparacionDTO> pagina = servicio().listarNeumaticosEnReparacion(
                SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaEnvio")));

        assertThat(series(pagina)).containsExactly("A-1", "A-2");
    }

    @Test
    @DisplayName("un servicio sin neumáticos en reparación devuelve una página vacía con total 0")
    void sinNeumaticos() {
        servicioActivo();
        when(neumaticoApi.buscarEnReparacion(eq(SERVICIO_ID), any(Pageable.class))).thenReturn(Page.empty());
        when(envioReparacionApi.ultimosEnvios(SERVICIO_ID, List.of())).thenReturn(Map.of());

        Page<NeumaticoEnReparacionDTO> pagina = servicio()
                .listarNeumaticosEnReparacion(SERVICIO_REPARACION_PUBLIC_ID, PageRequest.of(0, 10));

        assertThat(pagina.getContent()).isEmpty();
        assertThat(pagina.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("un servicio inexistente o dado de baja: 404 sin consultar neumáticos ni historial")
    void servicioInexistente() {
        when(servicioReparacionRepository.findByPublicIdAndDeletedAtIsNull(SERVICIO_REPARACION_PUBLIC_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio().listarNeumaticosEnReparacion(SERVICIO_REPARACION_PUBLIC_ID,
                PageRequest.of(0, 10))).isInstanceOf(EntidadNoEncontradaException.class);

        verifyNoInteractions(neumaticoApi, envioReparacionApi);
    }

    @Test
    @DisplayName("ordenar por otro campo: 400 sin consultar nada")
    void ordenInvalido() {
        assertThatThrownBy(() -> servicio().listarNeumaticosEnReparacion(SERVICIO_REPARACION_PUBLIC_ID,
                PageRequest.of(0, 10, Sort.by("marca")))).isInstanceOf(ParametroInvalidoException.class);

        verifyNoInteractions(servicioReparacionRepository, neumaticoApi, envioReparacionApi);
    }
}
