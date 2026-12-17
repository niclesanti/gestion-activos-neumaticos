package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.service;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_ALMACENAMIENTO_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_NOMBRE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.centroStockDestino;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.MARCA_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.PROVEEDOR_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_DESTINO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_DESTINO_NOMBRE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_REPARACION_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioDestino;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SLOT_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.marca;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumatico;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoEn;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoListado;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoNuevoRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.neumaticoUsadoRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.proveedorResumen;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadDuplicadaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.NeumaticoNoDisponibleException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoEnviadoAReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoIngresadoAStock;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.EnvioServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.ProveedorUbicacionNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.StockCentroAlmacenamiento;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.TipoUbicacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.UbicacionOperativaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.MarcaNeumaticoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoDetalleDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.EstadoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.Neumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.SituacionOperativa;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.NeumaticoComprado;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.mapper.NeumaticoMapper;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.mapper.NeumaticoMapperImpl;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.repository.MarcaNeumaticoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.repository.NeumaticoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.proveedores.api.ProveedorApi;
import static org.mockito.ArgumentMatchers.eq;

import java.time.LocalDate;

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
class NeumaticoServiceImplTest {

    private static final String USUARIO = UUID.randomUUID().toString();

    @Mock private EnsambladorAuditoria ensamblador;
    @Mock private NeumaticoRepository neumaticoRepository;
    @Mock private MarcaNeumaticoRepository marcaNeumaticoRepository;
    @Mock private ProveedorApi proveedorApi;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private ProveedorUbicacionNeumatico proveedorUnidad;
    @Mock private ProveedorUbicacionNeumatico proveedorCentro;
    @Mock private ProveedorUbicacionNeumatico proveedorServicio;
    @Mock private StockCentroAlmacenamiento stockCentroAlmacenamiento;
    @Mock private EnvioServicioReparacion envioServicioReparacion;

    /** Mapper real (generado por MapStruct): el servicio depende de cómo copia los datos. */
    private final NeumaticoMapper neumaticoMapper = new NeumaticoMapperImpl();

    private NeumaticoServiceImpl servicio;

    @BeforeEach
    void crearServicio() {
        servicio = new NeumaticoServiceImpl(ensamblador, neumaticoRepository, neumaticoMapper, marcaNeumaticoRepository,
                proveedorApi, eventPublisher, stockCentroAlmacenamiento, envioServicioReparacion,
                List.of(proveedorUnidad, proveedorCentro, proveedorServicio));
    }

    /** Simula el INSERT: la base asigna id y publicId. */
    private void guardarAsignandoIds() {
        when(neumaticoRepository.saveAndFlush(any(Neumatico.class))).thenAnswer(invocacion -> {
            Neumatico neumatico = invocacion.getArgument(0);
            neumatico.setId(100L);
            neumatico.setPublicId(UUID.randomUUID());
            return neumatico;
        });
    }

    private Neumatico neumaticoGuardado() {
        ArgumentCaptor<Neumatico> guardado = ArgumentCaptor.forClass(Neumatico.class);
        verify(neumaticoRepository).saveAndFlush(guardado.capture());
        return guardado.getValue();
    }

    private NeumaticoComprado eventoPublicado() {
        ArgumentCaptor<NeumaticoComprado> evento = ArgumentCaptor.forClass(NeumaticoComprado.class);
        verify(eventPublisher).publishEvent(evento.capture());
        return evento.getValue();
    }

    @Nested
    @DisplayName("registrarNeumatico")
    class RegistrarNeumatico {

        @Test
        @DisplayName("un neumático nuevo queda en espera y publica la compra con el proveedor")
        void nuevoConProveedor() {
            NeumaticoRequestDTO request = neumaticoNuevoRequest();
            when(neumaticoRepository.existsByNumeroSerie("ABC-123")).thenReturn(false);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            when(proveedorApi.buscarPorPublicId(PROVEEDOR_PUBLIC_ID)).thenReturn(Optional.of(proveedorResumen()));
            guardarAsignandoIds();

            NeumaticoResponseDTO respuesta = servicio.registrarNeumatico(request, USUARIO);

            Neumatico guardado = neumaticoGuardado();
            assertThat(guardado.getEnEspera()).isTrue();
            assertThat(guardado.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_ESPERA);
            assertThat(guardado.getTipoActual()).isEqualTo(request.tipoActual());
            assertThat(guardado.getMarca().getNombre()).isEqualTo("Fate");

            assertThat(respuesta.publicId()).isEqualTo(guardado.getPublicId());
            assertThat(respuesta.marcaNombre()).isEqualTo("Fate");
            assertThat(respuesta.situacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_ESPERA);

            NeumaticoComprado evento = eventoPublicado();
            assertThat(evento.neumaticoId()).isEqualTo(100L);
            assertThat(evento.numeroSerie()).isEqualTo("ABC-123");
            assertThat(evento.proveedorId()).isEqualTo(1L);
            assertThat(evento.nombreProveedor()).isEqualTo("Neumáticos del Litoral S.A.");
            assertThat(evento.usuario()).isEqualTo(USUARIO);
            assertThat(evento.comentario()).isEqualTo("Compra inicial");
            assertThat(evento.fecha()).isNotNull();
        }

        @Test
        @DisplayName("un neumático nuevo sin proveedor publica la compra sin proveedor")
        void nuevoSinProveedor() {
            NeumaticoRequestDTO base = neumaticoNuevoRequest();
            NeumaticoRequestDTO request = new NeumaticoRequestDTO(base.numeroSerie(), base.estadoActual(),
                    base.kilometrajeTotal(), base.kilometrajeUltimaReparacion(), base.tipoOrigen(), base.tipoActual(),
                    base.cantidadRecapados(), base.comentario(), base.marcaId(), null);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            guardarAsignandoIds();

            servicio.registrarNeumatico(request, USUARIO);

            NeumaticoComprado evento = eventoPublicado();
            assertThat(evento.proveedorId()).isNull();
            assertThat(evento.nombreProveedor()).isNull();
            verifyNoInteractions(proveedorApi);
        }

        @Test
        @DisplayName("un neumático usado no publica la compra e ignora el proveedor")
        void usadoSinEvento() {
            NeumaticoRequestDTO base = neumaticoUsadoRequest();
            NeumaticoRequestDTO request = new NeumaticoRequestDTO(base.numeroSerie(), base.estadoActual(),
                    base.kilometrajeTotal(), base.kilometrajeUltimaReparacion(), base.tipoOrigen(), base.tipoActual(),
                    base.cantidadRecapados(), base.comentario(), base.marcaId(), PROVEEDOR_PUBLIC_ID);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            guardarAsignandoIds();

            NeumaticoResponseDTO respuesta = servicio.registrarNeumatico(request, USUARIO);

            assertThat(respuesta.numeroSerie()).isNull();
            assertThat(respuesta.estadoActual()).isEqualTo(EstadoNeumatico.RECAPADO_USADO);
            verifyNoInteractions(proveedorApi, eventPublisher);
        }

        @Test
        @DisplayName("guarda el número de serie recortado y en mayúsculas")
        void normalizaNumeroSerie() {
            when(neumaticoRepository.existsByNumeroSerie("AB 12/X")).thenReturn(false);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            when(proveedorApi.buscarPorPublicId(PROVEEDOR_PUBLIC_ID)).thenReturn(Optional.of(proveedorResumen()));
            guardarAsignandoIds();

            servicio.registrarNeumatico(neumaticoRequest("  ab 12/x ", EstadoNeumatico.NUEVO, 0f, 0f, 0), USUARIO);

            assertThat(neumaticoGuardado().getNumeroSerie()).isEqualTo("AB 12/X");
        }

        @Test
        @DisplayName("un número de serie en blanco equivale a no tenerlo y no se busca duplicado")
        void numeroSerieEnBlanco() {
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            when(proveedorApi.buscarPorPublicId(PROVEEDOR_PUBLIC_ID)).thenReturn(Optional.of(proveedorResumen()));
            guardarAsignandoIds();

            servicio.registrarNeumatico(neumaticoRequest("   ", EstadoNeumatico.NUEVO, 0f, 0f, 0), USUARIO);

            assertThat(neumaticoGuardado().getNumeroSerie()).isNull();
            verify(neumaticoRepository, never()).existsByNumeroSerie(anyString());
        }

        @Test
        @DisplayName("un número de serie ya registrado se rechaza sin guardar ni publicar")
        void numeroSerieDuplicado() {
            when(neumaticoRepository.existsByNumeroSerie("ABC-123")).thenReturn(true);

            assertThatThrownBy(() -> servicio.registrarNeumatico(neumaticoRequest("abc-123", EstadoNeumatico.NUEVO,
                    0f, 0f, 0), USUARIO))
                    .isInstanceOf(EntidadDuplicadaException.class)
                    .hasMessage("Ya existe un neumático con el número de serie ABC-123");

            verify(neumaticoRepository, never()).saveAndFlush(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("un duplicado concurrente que frena la restricción UNIQUE también responde como duplicado")
        void duplicadoConcurrente() {
            when(neumaticoRepository.existsByNumeroSerie("ABC-123")).thenReturn(false);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            when(proveedorApi.buscarPorPublicId(PROVEEDOR_PUBLIC_ID)).thenReturn(Optional.of(proveedorResumen()));
            when(neumaticoRepository.saveAndFlush(any(Neumatico.class)))
                    .thenThrow(new DataIntegrityViolationException("uk_neumaticos_numero_serie"));

            assertThatThrownBy(() -> servicio.registrarNeumatico(neumaticoNuevoRequest(), USUARIO))
                    .isInstanceOf(EntidadDuplicadaException.class)
                    .hasCauseInstanceOf(DataIntegrityViolationException.class);

            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("una marca inexistente se rechaza")
        void marcaInexistente() {
            when(neumaticoRepository.existsByNumeroSerie("ABC-123")).thenReturn(false);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.registrarNeumatico(neumaticoNuevoRequest(), USUARIO))
                    .isInstanceOf(EntidadNoEncontradaException.class)
                    .hasMessage(NeumaticoServiceImpl.MENSAJE_MARCA_INEXISTENTE);

            verify(neumaticoRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("un proveedor inexistente se rechaza antes de guardar")
        void proveedorInexistente() {
            when(neumaticoRepository.existsByNumeroSerie("ABC-123")).thenReturn(false);
            when(marcaNeumaticoRepository.findById(MARCA_ID)).thenReturn(Optional.of(marca()));
            when(proveedorApi.buscarPorPublicId(PROVEEDOR_PUBLIC_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.registrarNeumatico(neumaticoNuevoRequest(), USUARIO))
                    .isInstanceOf(EntidadNoEncontradaException.class)
                    .hasMessage(NeumaticoServiceImpl.MENSAJE_PROVEEDOR_INEXISTENTE);

            verify(neumaticoRepository, never()).saveAndFlush(any());
            verifyNoInteractions(eventPublisher);
        }

    }

    @Nested
    @DisplayName("buscar")
    class Buscar {

        @Test
        @DisplayName("mapea la página al listado y agrega el desempate por publicId al orden pedido")
        void mapeaYDesempata() {
            Neumatico neumatico = neumatico(neumaticoNuevoRequest());
            when(neumaticoRepository.findAll(ArgumentMatchers.<Specification<Neumatico>>any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(neumatico), PageRequest.of(0, 10), 1));

            Page<NeumaticoListadoDTO> resultado = servicio.buscar(" abc ", MARCA_ID, EstadoNeumatico.NUEVO,
                    List.of(SituacionOperativa.EN_ESPERA), null, PageRequest.of(2, 5, Sort.by("numeroSerie").descending()));

            assertThat(resultado.getContent()).containsExactly(neumaticoListado(neumatico));
            assertThat(resultado.getTotalElements()).isEqualTo(1);
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            verify(neumaticoRepository).findAll(ArgumentMatchers.<Specification<Neumatico>>any(), pageable.capture());
            assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
            assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
            assertThat(pageable.getValue().getSort())
                    .isEqualTo(Sort.by(Sort.Order.desc("numeroSerie"), Sort.Order.asc("publicId")));
        }

        @Test
        @DisplayName("sin filtros ni orden consulta igual, ordenando solo por el desempate")
        void sinFiltros() {
            when(neumaticoRepository.findAll(ArgumentMatchers.<Specification<Neumatico>>any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of()));

            assertThat(servicio.buscar(null, null, null, null, null, PageRequest.of(0, 10)).getContent()).isEmpty();

            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            verify(neumaticoRepository).findAll(ArgumentMatchers.<Specification<Neumatico>>any(), pageable.capture());
            assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("publicId"));
        }

        @Test
        @DisplayName("rechaza ordenar por un campo no permitido, sin consultar")
        void rechazaOrdenNoPermitido() {
            PageRequest ordenInvalido = PageRequest.of(0, 10, Sort.by("id"));

            assertThatThrownBy(() -> servicio.buscar(null, null, null, null, null, ordenInvalido))
                    .isInstanceOf(ParametroInvalidoException.class);
            verifyNoInteractions(neumaticoRepository);
        }

        @Test
        @DisplayName("un centro inexistente devuelve una página vacía sin consultar neumáticos")
        void centroInexistente() {
            UUID centro = UUID.randomUUID();
            when(stockCentroAlmacenamiento.buscarIdPorPublicId(centro)).thenReturn(Optional.empty());

            Page<NeumaticoListadoDTO> resultado = servicio.buscar(null, null, null,
                    List.of(SituacionOperativa.EN_STOCK), centro, PageRequest.of(0, 10));

            assertThat(resultado.getContent()).isEmpty();
            assertThat(resultado.getTotalElements()).isZero();
            verifyNoInteractions(neumaticoRepository);
        }

        @Test
        @DisplayName("con centro existente filtra y cada fila en stock trae el nombre del centro, resuelto por lote")
        void conCentroYNombres() {
            UUID centro = UUID.randomUUID();
            Neumatico enStock = neumaticoEn(SituacionOperativa.EN_STOCK);
            Neumatico enEspera = neumatico(neumaticoUsadoRequest());
            when(stockCentroAlmacenamiento.buscarIdPorPublicId(centro)).thenReturn(Optional.of(CENTRO_ID));
            when(neumaticoRepository.findAll(ArgumentMatchers.<Specification<Neumatico>>any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(enStock, enEspera), PageRequest.of(0, 10), 2));
            when(stockCentroAlmacenamiento.buscarNombresPorIds(List.of(CENTRO_ID)))
                    .thenReturn(Map.of(CENTRO_ID, "Depósito Central"));

            Page<NeumaticoListadoDTO> resultado = servicio.buscar(null, null, null,
                    List.of(SituacionOperativa.EN_STOCK, SituacionOperativa.EN_ESPERA), centro, PageRequest.of(0, 10));

            assertThat(resultado.getContent()).containsExactly(neumaticoListado(enStock, "Depósito Central"),
                    neumaticoListado(enEspera));
            verify(stockCentroAlmacenamiento).buscarNombresPorIds(List.of(CENTRO_ID));
        }
    }

    @Nested
    @DisplayName("obtenerDetalle")
    class ObtenerDetalle {

        @BeforeEach
        void tiposDeProveedor() {
            lenient().when(proveedorUnidad.tipo()).thenReturn(TipoUbicacion.UNIDAD);
            lenient().when(proveedorCentro.tipo()).thenReturn(TipoUbicacion.CENTRO_ALMACENAMIENTO);
            lenient().when(proveedorServicio.tipo()).thenReturn(TipoUbicacion.SERVICIO_REPARACION);
        }

        private void sinConsultar(ProveedorUbicacionNeumatico... proveedores) {
            for (ProveedorUbicacionNeumatico proveedor : proveedores) {
                verify(proveedor, never()).buscar(any());
            }
        }

        private Neumatico encontrado(Neumatico neumatico) {
            when(neumaticoRepository.findByPublicIdAndDeletedAtIsNull(neumatico.getPublicId()))
                    .thenReturn(Optional.of(neumatico));
            return neumatico;
        }

        @Test
        @DisplayName("montado: pide la unidad y la posición al proveedor de unidades, solo a ese")
        void montado() {
            Neumatico neumatico = encontrado(neumaticoEn(SituacionOperativa.MONTADO));
            when(proveedorUnidad.buscar(SLOT_ID)).thenReturn(Optional.of(UbicacionOperativaDTO.deUnidad("AB123CD", "E1-IZQ")));

            NeumaticoDetalleDTO detalle = servicio.obtenerDetalle(neumatico.getPublicId());

            assertThat(detalle.ubicacion()).isEqualTo(UbicacionOperativaDTO.deUnidad("AB123CD", "E1-IZQ"));
            assertThat(detalle.marca()).isEqualTo("Fate");
            assertThat(detalle.situacionOperativaVigente()).isEqualTo(SituacionOperativa.MONTADO);
            sinConsultar(proveedorCentro, proveedorServicio);
        }

        @Test
        @DisplayName("en stock: pide el centro al proveedor de almacenamiento")
        void enStock() {
            Neumatico neumatico = encontrado(neumaticoEn(SituacionOperativa.EN_STOCK));
            when(proveedorCentro.buscar(CENTRO_ID)).thenReturn(Optional.of(UbicacionOperativaDTO.deCentro(CENTRO_ALMACENAMIENTO_PUBLIC_ID, "Depósito Central")));

            assertThat(servicio.obtenerDetalle(neumatico.getPublicId()).ubicacion())
                    .isEqualTo(UbicacionOperativaDTO.deCentro(CENTRO_ALMACENAMIENTO_PUBLIC_ID, "Depósito Central"));
            sinConsultar(proveedorUnidad, proveedorServicio);
        }

        @Test
        @DisplayName("en reparación: pide el servicio al proveedor de reparación")
        void enReparacion() {
            Neumatico neumatico = encontrado(neumaticoEn(SituacionOperativa.EN_REPARACION));
            when(proveedorServicio.buscar(SERVICIO_ID)).thenReturn(Optional.of(UbicacionOperativaDTO.deServicio(SERVICIO_REPARACION_PUBLIC_ID, "Gomería Sur")));

            assertThat(servicio.obtenerDetalle(neumatico.getPublicId()).ubicacion())
                    .isEqualTo(UbicacionOperativaDTO.deServicio(SERVICIO_REPARACION_PUBLIC_ID, "Gomería Sur"));
            sinConsultar(proveedorUnidad, proveedorCentro);
        }

        @ParameterizedTest
        @EnumSource(value = SituacionOperativa.class, names = { "EN_ESPERA", "DE_BAJA" })
        @DisplayName("en espera o de baja: ubicación vacía sin consultar a ningún módulo")
        void sinUbicacion(SituacionOperativa situacion) {
            Neumatico neumatico = encontrado(neumaticoEn(situacion));

            NeumaticoDetalleDTO detalle = servicio.obtenerDetalle(neumatico.getPublicId());

            assertThat(detalle.ubicacion()).isEqualTo(UbicacionOperativaDTO.vacia());
            assertThat(detalle.situacionOperativaVigente()).isEqualTo(situacion);
            sinConsultar(proveedorUnidad, proveedorCentro, proveedorServicio);
        }

        @Test
        @DisplayName("con estado DE_BAJA no muestra ubicación aunque la situación sea otra")
        void estadoDeBaja() {
            Neumatico neumatico = neumaticoEn(SituacionOperativa.MONTADO);
            neumatico.setEstadoActual(EstadoNeumatico.DE_BAJA);
            encontrado(neumatico);

            assertThat(servicio.obtenerDetalle(neumatico.getPublicId()).ubicacion())
                    .isEqualTo(UbicacionOperativaDTO.vacia());
            sinConsultar(proveedorUnidad, proveedorCentro, proveedorServicio);
        }

        @Test
        @DisplayName("si la referencia es nula queda vacía, sin consultar")
        void referenciaNula() {
            Neumatico neumatico = neumaticoEn(SituacionOperativa.MONTADO);
            neumatico.setSlotMontadoId(null);
            encontrado(neumatico);

            assertThat(servicio.obtenerDetalle(neumatico.getPublicId()).ubicacion())
                    .isEqualTo(UbicacionOperativaDTO.vacia());
            sinConsultar(proveedorUnidad, proveedorCentro, proveedorServicio);
        }

        @Test
        @DisplayName("si la referencia ya no existe queda vacía, sin error")
        void referenciaInexistente() {
            Neumatico neumatico = encontrado(neumaticoEn(SituacionOperativa.EN_STOCK));
            when(proveedorCentro.buscar(CENTRO_ID)).thenReturn(Optional.empty());

            assertThat(servicio.obtenerDetalle(neumatico.getPublicId()).ubicacion())
                    .isEqualTo(UbicacionOperativaDTO.vacia());
        }

        @Test
        @DisplayName("inexistente o con baja lógica: 404, sin consultar ubicaciones")
        void inexistente() {
            UUID publicId = UUID.randomUUID();
            when(neumaticoRepository.findByPublicIdAndDeletedAtIsNull(publicId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.obtenerDetalle(publicId))
                    .isInstanceOf(EntidadNoEncontradaException.class)
                    .hasMessage(NeumaticoServiceImpl.MENSAJE_NEUMATICO_INEXISTENTE);
            sinConsultar(proveedorUnidad, proveedorCentro, proveedorServicio);
        }
    }

    @Nested
    @DisplayName("ingresarACentro")
    class IngresarACentro {

        @BeforeEach
        void ubicacionDelDestino() {
            lenient().when(proveedorCentro.tipo()).thenReturn(TipoUbicacion.CENTRO_ALMACENAMIENTO);
            lenient().when(proveedorCentro.buscar(CENTRO_DESTINO_ID))
                    .thenReturn(Optional.of(UbicacionOperativaDTO.deCentro(CENTRO_ALMACENAMIENTO_PUBLIC_ID, CENTRO_DESTINO_NOMBRE)));
        }

        private Neumatico bloqueado(Neumatico neumatico) {
            when(neumaticoRepository.findParaActualizarByPublicId(neumatico.getPublicId()))
                    .thenReturn(Optional.of(neumatico));
            return neumatico;
        }

        private void destinoExiste() {
            when(stockCentroAlmacenamiento.buscarIdPorPublicId(CENTRO_ALMACENAMIENTO_PUBLIC_ID))
                    .thenReturn(Optional.of(CENTRO_DESTINO_ID));
        }

        private void guardaLoRecibido() {
            when(neumaticoRepository.saveAndFlush(any(Neumatico.class)))
                    .thenAnswer(invocacion -> invocacion.getArgument(0));
        }

        @Test
        @DisplayName("CA5: en espera: queda en stock en el destino, sin origen, y publica el evento con el usuario")
        void enEspera() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_ESPERA));
            destinoExiste();
            guardaLoRecibido();
            when(stockCentroAlmacenamiento.ingresarNeumatico(CENTRO_DESTINO_ID, null)).thenReturn(centroStockDestino());

            NeumaticoDetalleDTO detalle = servicio.ingresarACentro(neumatico.getPublicId(),
                    CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO);

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_STOCK);
            assertThat(neumatico.getEnEspera()).isFalse();
            assertThat(neumatico.getCentroAlmacenamientoId()).isEqualTo(CENTRO_DESTINO_ID);
            assertThat(neumatico.getSlotMontadoId()).isNull();
            assertThat(neumatico.getServicioReparacionId()).isNull();
            assertThat(detalle.situacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_STOCK);
            assertThat(detalle.ubicacion()).isEqualTo(UbicacionOperativaDTO.deCentro(CENTRO_ALMACENAMIENTO_PUBLIC_ID, CENTRO_DESTINO_NOMBRE));
            ArgumentCaptor<NeumaticoIngresadoAStock> evento = ArgumentCaptor.forClass(NeumaticoIngresadoAStock.class);
            verify(eventPublisher).publishEvent(evento.capture());
            assertThat(evento.getValue().neumaticoId()).isEqualTo(neumatico.getId());
            assertThat(evento.getValue().numeroSerie()).isEqualTo("ABC-123");
            assertThat(evento.getValue().centroId()).isEqualTo(CENTRO_DESTINO_ID);
            assertThat(evento.getValue().nombreCentro()).isEqualTo(CENTRO_DESTINO_NOMBRE);
            assertThat(evento.getValue().usuario()).isEqualTo(USUARIO);
            assertThat(evento.getValue().fecha()).isNotNull();
        }

        @Test
        @DisplayName("CA8: en stock en otro centro: lo traslada pasando el centro de origen al puerto")
        void traslado() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_STOCK));
            destinoExiste();
            guardaLoRecibido();
            when(stockCentroAlmacenamiento.ingresarNeumatico(CENTRO_DESTINO_ID, CENTRO_ID))
                    .thenReturn(centroStockDestino());

            servicio.ingresarACentro(neumatico.getPublicId(), CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO);

            assertThat(neumatico.getCentroAlmacenamientoId()).isEqualTo(CENTRO_DESTINO_ID);
            verify(stockCentroAlmacenamiento).ingresarNeumatico(CENTRO_DESTINO_ID, CENTRO_ID);
            verify(eventPublisher).publishEvent(any(NeumaticoIngresadoAStock.class));
        }

        @Test
        @DisplayName("ya está en ese mismo centro: 409 sin tocar stock, neumático ni evento")
        void mismoCentro() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_STOCK));
            neumatico.setCentroAlmacenamientoId(CENTRO_DESTINO_ID);
            destinoExiste();

            assertThatThrownBy(() -> servicio.ingresarACentro(neumatico.getPublicId(),
                    CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO)).isInstanceOf(NeumaticoNoDisponibleException.class);

            verify(stockCentroAlmacenamiento, never()).ingresarNeumatico(any(), any());
            verify(neumaticoRepository, never()).saveAndFlush(any());
            verifyNoInteractions(eventPublisher);
        }

        @ParameterizedTest
        @EnumSource(value = SituacionOperativa.class, names = { "MONTADO", "EN_REPARACION", "DE_BAJA" })
        @DisplayName("CA7: montado, en reparación o de baja: 409 sin consultar ni tocar el stock ni publicar")
        void noDisponible(SituacionOperativa situacion) {
            Neumatico neumatico = bloqueado(neumaticoEn(situacion));

            assertThatThrownBy(() -> servicio.ingresarACentro(neumatico.getPublicId(),
                    CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO)).isInstanceOf(NeumaticoNoDisponibleException.class);

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(situacion);
            verifyNoInteractions(stockCentroAlmacenamiento, eventPublisher);
            verify(neumaticoRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("estado técnico de baja: 409 aunque la situación sea en espera")
        void estadoDeBaja() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_ESPERA));
            neumatico.setEstadoActual(EstadoNeumatico.DE_BAJA);

            assertThatThrownBy(() -> servicio.ingresarACentro(neumatico.getPublicId(),
                    CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO)).isInstanceOf(NeumaticoNoDisponibleException.class);

            verifyNoInteractions(stockCentroAlmacenamiento, eventPublisher);
        }

        @Test
        @DisplayName("neumático inexistente o con baja lógica: 404")
        void neumaticoInexistente() {
            UUID publicId = UUID.randomUUID();
            when(neumaticoRepository.findParaActualizarByPublicId(publicId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.ingresarACentro(publicId, CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO))
                    .isInstanceOf(EntidadNoEncontradaException.class)
                    .hasMessage(NeumaticoServiceImpl.MENSAJE_NEUMATICO_INEXISTENTE);

            verifyNoInteractions(stockCentroAlmacenamiento, eventPublisher);
        }

        @Test
        @DisplayName("centro inexistente: 404 sin cambios ni evento")
        void centroInexistente() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_ESPERA));
            when(stockCentroAlmacenamiento.buscarIdPorPublicId(CENTRO_ALMACENAMIENTO_PUBLIC_ID))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.ingresarACentro(neumatico.getPublicId(),
                    CENTRO_ALMACENAMIENTO_PUBLIC_ID, USUARIO)).isInstanceOf(EntidadNoEncontradaException.class);

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_ESPERA);
            verify(stockCentroAlmacenamiento, never()).ingresarNeumatico(any(), any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("enviarAReparacion")
    class EnviarAReparacion {

        @BeforeEach
        void ubicacionDelServicio() {
            lenient().when(proveedorServicio.tipo()).thenReturn(TipoUbicacion.SERVICIO_REPARACION);
            lenient().when(proveedorServicio.buscar(SERVICIO_DESTINO_ID))
                    .thenReturn(Optional.of(UbicacionOperativaDTO.deServicio(SERVICIO_REPARACION_PUBLIC_ID, SERVICIO_DESTINO_NOMBRE)));
        }

        private Neumatico bloqueado(Neumatico neumatico) {
            when(neumaticoRepository.findParaActualizarByPublicId(neumatico.getPublicId()))
                    .thenReturn(Optional.of(neumatico));
            return neumatico;
        }

        private void guardaLoRecibido() {
            when(neumaticoRepository.saveAndFlush(any(Neumatico.class)))
                    .thenAnswer(invocacion -> invocacion.getArgument(0));
        }

        private NeumaticoDetalleDTO enviar(Neumatico neumatico, String comentario) {
            return servicio.enviarAReparacion(neumatico.getPublicId(), SERVICIO_REPARACION_PUBLIC_ID,
                    TipoReparacion.RECAPADO, comentario, USUARIO);
        }

        @Test
        @DisplayName("CA5/CA9: en espera: queda en reparación en el servicio, sin tocar el stock, el estado técnico ni los recapados")
        void enEspera() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_ESPERA));
            neumatico.setCentroAlmacenamientoId(null);
            neumatico.setSlotMontadoId(null);
            EstadoNeumatico estado = neumatico.getEstadoActual();
            Integer recapados = neumatico.getCantidadRecapados();
            guardaLoRecibido();
            when(envioServicioReparacion.registrarEnvio(SERVICIO_REPARACION_PUBLIC_ID)).thenReturn(servicioDestino());

            NeumaticoDetalleDTO detalle = enviar(neumatico, "  Hombro izquierdo  ");

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_REPARACION);
            assertThat(neumatico.getEnEspera()).isFalse();
            assertThat(neumatico.getServicioReparacionId()).isEqualTo(SERVICIO_DESTINO_ID);
            assertThat(neumatico.getCentroAlmacenamientoId()).isNull();
            assertThat(neumatico.getSlotMontadoId()).isNull();
            assertThat(neumatico.getEstadoActual()).isEqualTo(estado);
            assertThat(neumatico.getCantidadRecapados()).isEqualTo(recapados);
            assertThat(detalle.situacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_REPARACION);
            assertThat(detalle.ubicacion()).isEqualTo(UbicacionOperativaDTO.deServicio(SERVICIO_REPARACION_PUBLIC_ID, SERVICIO_DESTINO_NOMBRE));
            verify(stockCentroAlmacenamiento, never()).retirarNeumatico(any());
            ArgumentCaptor<NeumaticoEnviadoAReparacion> evento = ArgumentCaptor.forClass(NeumaticoEnviadoAReparacion.class);
            verify(eventPublisher).publishEvent(evento.capture());
            assertThat(evento.getValue().neumaticoId()).isEqualTo(neumatico.getId());
            assertThat(evento.getValue().numeroSerie()).isEqualTo("ABC-123");
            assertThat(evento.getValue().servicioId()).isEqualTo(SERVICIO_DESTINO_ID);
            assertThat(evento.getValue().nombreServicio()).isEqualTo(SERVICIO_DESTINO_NOMBRE);
            assertThat(evento.getValue().tipoReparacion()).isEqualTo(TipoReparacion.RECAPADO);
            assertThat(evento.getValue().comentario()).isEqualTo("Hombro izquierdo");
            assertThat(evento.getValue().usuario()).isEqualTo(USUARIO);
            assertThat(evento.getValue().fecha()).isNotNull();
        }

        @Test
        @DisplayName("CA6: en stock: el centro de origen lo descuenta y el comentario vacío queda en null")
        void enStock() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_STOCK));
            guardaLoRecibido();
            when(envioServicioReparacion.registrarEnvio(SERVICIO_REPARACION_PUBLIC_ID)).thenReturn(servicioDestino());

            enviar(neumatico, "   ");

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_REPARACION);
            assertThat(neumatico.getCentroAlmacenamientoId()).isNull();
            verify(stockCentroAlmacenamiento).retirarNeumatico(CENTRO_ID);
            ArgumentCaptor<NeumaticoEnviadoAReparacion> evento = ArgumentCaptor.forClass(NeumaticoEnviadoAReparacion.class);
            verify(eventPublisher).publishEvent(evento.capture());
            assertThat(evento.getValue().comentario()).isNull();
        }

        @Test
        @DisplayName("CA10: montado: 409 que pide desmontar primero, sin tocar servicio, stock ni evento")
        void montado() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.MONTADO));

            assertThatThrownBy(() -> enviar(neumatico, null))
                    .isInstanceOf(NeumaticoNoDisponibleException.class)
                    .hasMessageContaining("Primero desmontá");

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.MONTADO);
            verifyNoInteractions(envioServicioReparacion, stockCentroAlmacenamiento, eventPublisher);
            verify(neumaticoRepository, never()).saveAndFlush(any());
        }

        @ParameterizedTest
        @EnumSource(value = SituacionOperativa.class, names = { "EN_REPARACION", "DE_BAJA" })
        @DisplayName("CA11: en reparación o de baja: 409 sin cambios ni evento")
        void noDisponible(SituacionOperativa situacion) {
            Neumatico neumatico = bloqueado(neumaticoEn(situacion));

            assertThatThrownBy(() -> enviar(neumatico, null)).isInstanceOf(NeumaticoNoDisponibleException.class);

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(situacion);
            verifyNoInteractions(envioServicioReparacion, stockCentroAlmacenamiento, eventPublisher);
            verify(neumaticoRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("CA11: estado técnico de baja: 409 aunque la situación sea en espera")
        void estadoDeBaja() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_ESPERA));
            neumatico.setEstadoActual(EstadoNeumatico.DE_BAJA);

            assertThatThrownBy(() -> enviar(neumatico, null)).isInstanceOf(NeumaticoNoDisponibleException.class);

            verifyNoInteractions(envioServicioReparacion, stockCentroAlmacenamiento, eventPublisher);
        }

        @Test
        @DisplayName("neumático inexistente o con baja lógica: 404")
        void neumaticoInexistente() {
            UUID publicId = UUID.randomUUID();
            when(neumaticoRepository.findParaActualizarByPublicId(publicId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.enviarAReparacion(publicId, SERVICIO_REPARACION_PUBLIC_ID,
                    TipoReparacion.HOMBROS, null, USUARIO))
                    .isInstanceOf(EntidadNoEncontradaException.class)
                    .hasMessage(NeumaticoServiceImpl.MENSAJE_NEUMATICO_INEXISTENTE);

            verifyNoInteractions(envioServicioReparacion, stockCentroAlmacenamiento, eventPublisher);
        }

        @Test
        @DisplayName("servicio inexistente o dado de baja: 404 sin descontar el stock, cambiar el neumático ni publicar")
        void servicioInexistente() {
            Neumatico neumatico = bloqueado(neumaticoEn(SituacionOperativa.EN_STOCK));
            when(envioServicioReparacion.registrarEnvio(SERVICIO_REPARACION_PUBLIC_ID))
                    .thenThrow(new EntidadNoEncontradaException("El servicio de reparación indicado no existe"));

            assertThatThrownBy(() -> enviar(neumatico, null)).isInstanceOf(EntidadNoEncontradaException.class);

            assertThat(neumatico.getSituacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_STOCK);
            verify(stockCentroAlmacenamiento, never()).retirarNeumatico(any());
            verify(neumaticoRepository, never()).saveAndFlush(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("listarMarcas")
    class ListarMarcas {

        @Test
        @DisplayName("devuelve las marcas en el orden del repositorio")
        void devuelveLasMarcas() {
            when(marcaNeumaticoRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(marca()));

            assertThat(servicio.listarMarcas()).containsExactly(new MarcaNeumaticoResponseDTO(MARCA_ID, "Fate"));
        }

    }


    @Nested
    @DisplayName("listarAuditoria")
    class ListarAuditoria {

        @Test
        @DisplayName("aplica los filtros y ensambla la página de fichas")
        void ensamblaLaPagina() {
            Page<Neumatico> pagina = new PageImpl<>(List.of(new Neumatico()));
            Page<RegistroAuditoriaDTO> esperado = new PageImpl<>(List.of());
            when(neumaticoRepository.findAll(ArgumentMatchers.<Specification<Neumatico>>any(), any(Pageable.class))).thenReturn(pagina);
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
