package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.AUDITOR_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.NEUMATICO_MONTADO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.NEUMATICO_MONTADO_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.auditor;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoAsignacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoCompra;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoEnvioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoEnvioReparacionDTO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoStock;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoStockDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditoresResolver;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.NeumaticoApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.TipoEventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.mapper.EventoNeumaticoMapperImpl;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;

@ExtendWith(MockitoExtension.class)
class HistorialNeumaticoServiceImplTest {

    @Mock private EventoNeumaticoRepository eventoNeumaticoRepository;
    @Mock private NeumaticoApi neumaticoApi;
    @Mock private AuditoresResolver auditoresResolver;

    private HistorialNeumaticoServiceImpl servicio() {
        return new HistorialNeumaticoServiceImpl(eventoNeumaticoRepository, neumaticoApi, auditoresResolver,
                new EventoNeumaticoMapperImpl());
    }

    @Test
    @DisplayName("lista la página con orden fijo fecha e id descendentes, ignorando el orden pedido")
    void ordenFijo() {
        when(neumaticoApi.buscarIdActivoPorPublicId(NEUMATICO_MONTADO_PUBLIC_ID)).thenReturn(NEUMATICO_MONTADO_ID);
        when(eventoNeumaticoRepository.findByNeumaticoId(eq(NEUMATICO_MONTADO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<EventoNeumatico>(List.of(eventoAsignacion(), eventoCompra())));
        when(auditoresResolver.resolver(Set.of(AUDITOR_PUBLIC_ID)))
                .thenReturn(Map.of(AUDITOR_PUBLIC_ID, auditor()));
        Pageable pedido = PageRequest.of(2, 15, Sort.by("comentario"));

        Page<EventoNeumaticoDTO> pagina = servicio().listarEventos(NEUMATICO_MONTADO_PUBLIC_ID, pedido);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventoNeumaticoRepository).findByNeumaticoId(eq(NEUMATICO_MONTADO_ID), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(15);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
        assertThat(pagina.getContent()).extracting(EventoNeumaticoDTO::tipo)
                .containsExactly(TipoEventoNeumatico.ASIGNACION, TipoEventoNeumatico.COMPRA);
        assertThat(pagina.getContent()).allSatisfy(dto -> assertThat(dto.registradoPor()).isEqualTo(auditor()));
    }

    @Test
    @DisplayName("un ingreso a stock del historial sale con su centro de almacenamiento y su firmante")
    void eventoDeStock() {
        when(neumaticoApi.buscarIdActivoPorPublicId(NEUMATICO_MONTADO_PUBLIC_ID)).thenReturn(NEUMATICO_MONTADO_ID);
        when(eventoNeumaticoRepository.findByNeumaticoId(eq(NEUMATICO_MONTADO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<EventoNeumatico>(List.of(eventoStock())));
        when(auditoresResolver.resolver(Set.of(AUDITOR_PUBLIC_ID)))
                .thenReturn(Map.of(AUDITOR_PUBLIC_ID, auditor()));

        Page<EventoNeumaticoDTO> pagina = servicio().listarEventos(NEUMATICO_MONTADO_PUBLIC_ID, PageRequest.of(0, 10));

        assertThat(pagina.getContent()).containsExactly(eventoStockDTO());
    }

    @Test
    @DisplayName("un envío a reparación del historial sale con su servicio, su tipo y su firmante")
    void eventoDeEnvioAReparacion() {
        when(neumaticoApi.buscarIdActivoPorPublicId(NEUMATICO_MONTADO_PUBLIC_ID)).thenReturn(NEUMATICO_MONTADO_ID);
        when(eventoNeumaticoRepository.findByNeumaticoId(eq(NEUMATICO_MONTADO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<EventoNeumatico>(List.of(eventoEnvioReparacion())));
        when(auditoresResolver.resolver(Set.of(AUDITOR_PUBLIC_ID)))
                .thenReturn(Map.of(AUDITOR_PUBLIC_ID, auditor()));

        Page<EventoNeumaticoDTO> pagina = servicio().listarEventos(NEUMATICO_MONTADO_PUBLIC_ID, PageRequest.of(0, 10));

        assertThat(pagina.getContent()).containsExactly(eventoEnvioReparacionDTO());
    }

    @Test
    @DisplayName("resuelve los firmantes de la página en una sola llamada, sin repetirlos")
    void firmantesUnaVez() {
        when(neumaticoApi.buscarIdActivoPorPublicId(NEUMATICO_MONTADO_PUBLIC_ID)).thenReturn(NEUMATICO_MONTADO_ID);
        when(eventoNeumaticoRepository.findByNeumaticoId(eq(NEUMATICO_MONTADO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<EventoNeumatico>(List.of(eventoAsignacion(), eventoCompra())));
        when(auditoresResolver.resolver(Set.of(AUDITOR_PUBLIC_ID))).thenReturn(Map.of());

        Page<EventoNeumaticoDTO> pagina = servicio().listarEventos(NEUMATICO_MONTADO_PUBLIC_ID, PageRequest.of(0, 10));

        verify(auditoresResolver).resolver(Set.of(AUDITOR_PUBLIC_ID));
        assertThat(pagina.getContent().get(0).registradoPor().nombreUsuario()).isNull();
    }

    @Test
    @DisplayName("sin firmantes resolubles no consulta a los usuarios")
    void sinFirmantes() {
        EventoNeumatico evento = eventoCompra();
        evento.setUsuario("sistema");
        when(neumaticoApi.buscarIdActivoPorPublicId(NEUMATICO_MONTADO_PUBLIC_ID)).thenReturn(NEUMATICO_MONTADO_ID);
        when(eventoNeumaticoRepository.findByNeumaticoId(eq(NEUMATICO_MONTADO_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<EventoNeumatico>(List.of(evento)));

        Page<EventoNeumaticoDTO> pagina = servicio().listarEventos(NEUMATICO_MONTADO_PUBLIC_ID, PageRequest.of(0, 10));

        assertThat(pagina.getContent().get(0).registradoPor()).isNull();
        verifyNoInteractions(auditoresResolver);
    }

    @Test
    @DisplayName("neumático inexistente o con baja lógica: 404 sin consultar el historial")
    void neumaticoInexistente() {
        UUID publicId = UUID.randomUUID();
        when(neumaticoApi.buscarIdActivoPorPublicId(publicId)).thenThrow(new EntidadNoEncontradaException("x"));

        assertThatThrownBy(() -> servicio().listarEventos(publicId, PageRequest.of(0, 10)))
                .isInstanceOf(EntidadNoEncontradaException.class);
        verifyNoInteractions(eventoNeumaticoRepository, auditoresResolver);
    }
}
