package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.controller;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.NEUMATICO_MONTADO_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoAsignacionDTO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoCompraDTO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoEnvioReparacionDTO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoStockDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.document;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.pathParameters;
import static org.springframework.restdocs.request.RequestDocumentation.queryParameters;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restdocs.test.autoconfigure.AutoConfigureRestDocs;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.restdocs.payload.JsonFieldType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.CorsConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.PaginacionConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.NivelAccesoVigente;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.SecurityConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.web.JsonSecurityErrorHandler;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service.HistorialNeumaticoService;

@WebMvcTest(HistorialNeumaticoController.class)
@Import({ SecurityConfig.class, JsonSecurityErrorHandler.class, CorsConfig.class, PaginacionConfig.class })
@AutoConfigureRestDocs
class HistorialNeumaticoControllerTest {

    private static final String EVENTOS = "/api/v1/neumaticos/{publicId}/eventos";

    @Autowired private MockMvc mockMvc;
    @MockitoBean private HistorialNeumaticoService historialNeumaticoService;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private NivelAccesoVigente nivelAccesoVigente;

    private static RequestPostProcessor usuario(String nivel) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString())).authorities(new SimpleGrantedAuthority(nivel));
    }

    private Pageable pageableUsado() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(historialNeumaticoService).listarEventos(eq(NEUMATICO_MONTADO_PUBLIC_ID), pageable.capture());
        return pageable.getValue();
    }

    private void devolverEventos() {
        List<EventoNeumaticoDTO> eventos = List.of(eventoStockDTO(), eventoAsignacionDTO(), eventoCompraDTO(),
                eventoEnvioReparacionDTO());
        when(historialNeumaticoService.listarEventos(eq(NEUMATICO_MONTADO_PUBLIC_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(eventos, PageRequest.of(0, 10), 4));
    }

    @Test
    @DisplayName("200 con los eventos de cada tipo, sin ids internos")
    void listaConLector() throws Exception {
        devolverEventos();

        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID).with(usuario("ROLE_LECTOR"))
                        .param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tipo").value("ENVIO_STOCK"))
                .andExpect(jsonPath("$.content[0].centroAlmacenamiento").value("Depósito Norte"))
                .andExpect(jsonPath("$.content[0].centroAlmacenamientoId").doesNotExist())
                .andExpect(jsonPath("$.content[1].tipo").value("ASIGNACION"))
                .andExpect(jsonPath("$.content[1].unidad").value("AB123CD"))
                .andExpect(jsonPath("$.content[1].posicion").value("E1-IZQ"))
                .andExpect(jsonPath("$.content[1].conductor").value("Juan Pérez"))
                .andExpect(jsonPath("$.content[2].tipo").value("COMPRA"))
                .andExpect(jsonPath("$.content[2].proveedor").value("Neumáticos del Litoral S.A."))
                .andExpect(jsonPath("$.content[2].registradoPor.nombreApellido").value("Victoria Editora"))
                .andExpect(jsonPath("$.content[2].id").doesNotExist())
                .andExpect(jsonPath("$.content[3].tipo").value("ENVIO_REPARACION"))
                .andExpect(jsonPath("$.content[3].servicioReparacion").value("Gomería Del Centro"))
                .andExpect(jsonPath("$.content[3].tipoReparacion").value("RECAPADO"))
                .andExpect(jsonPath("$.content[3].servicioReparacionId").doesNotExist())
                .andExpect(jsonPath("$.page.totalElements").value(4))
                .andDo(document("neumatico-historial",
                        preprocessRequest(prettyPrint()),
                        preprocessResponse(prettyPrint()),
                        pathParameters(parameterWithName("publicId").description("Identificador público del neumático")),
                        queryParameters(
                                parameterWithName("page").description("Página, desde 0"),
                                parameterWithName("size").description("Tamaño de página (10 por defecto, máximo 20)")),
                        responseFields(
                                fieldWithPath("content[].tipo").description("Tipo de evento (COMPRA, ASIGNACION, DESASIGNACION, ENVIO_STOCK, ENVIO_REPARACION)"),
                                fieldWithPath("content[].fecha").description("Fecha y hora del evento (UTC)"),
                                fieldWithPath("content[].comentario").description("Comentario del evento").optional(),
                                fieldWithPath("content[].proveedor").description("Proveedor (solo en compras)").optional(),
                                fieldWithPath("content[].unidad").description("Patente de la unidad (asignación y desasignación)").optional(),
                                fieldWithPath("content[].posicion").description("Posición en la unidad (asignación y desasignación)").optional(),
                                fieldWithPath("content[].conductor").description("Conductor (solo en asignaciones, si corresponde)").optional(),
                                fieldWithPath("content[].centroAlmacenamiento").description("Centro de almacenamiento (solo en ingresos a stock)").optional()
                                        .type(JsonFieldType.STRING),
                                fieldWithPath("content[].servicioReparacion").description("Servicio de reparación de destino (solo en envíos a reparación)").optional()
                                        .type(JsonFieldType.STRING),
                                fieldWithPath("content[].tipoReparacion").description("Tipo de reparación pedida: HOMBROS, RECAPADO, VULCANIZADO u OTROS (solo en envíos a reparación)").optional()
                                        .type(JsonFieldType.STRING),
                                fieldWithPath("content[].registradoPor.publicId").description("Identificador público de quien registró el evento"),
                                fieldWithPath("content[].registradoPor.nombreUsuario").description("Nombre de usuario (null si ya no existe)").optional(),
                                fieldWithPath("content[].registradoPor.nombreApellido").description("Nombre y apellido (null si ya no existe)").optional(),
                                fieldWithPath("page.size").description("Tamaño de página"),
                                fieldWithPath("page.number").description("Número de página, desde 0"),
                                fieldWithPath("page.totalElements").description("Total de eventos"),
                                fieldWithPath("page.totalPages").description("Total de páginas"))));

        assertThat(pageableUsado().getPageSize()).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(strings = { "ROLE_EDITOR", "ROLE_ADMINISTRADOR" })
    @DisplayName("200 también para editor y administrador")
    void listaConEditorYAdministrador(String nivel) throws Exception {
        devolverEventos();

        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID).with(usuario(nivel))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("sin parámetros: primera página de 10")
    void tamanioPorDefecto() throws Exception {
        devolverEventos();

        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID).with(usuario("ROLE_LECTOR")))
                .andExpect(status().isOk());

        Pageable pageable = pageableUsado();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO);
    }

    @Test
    @DisplayName("un tamaño mayor al máximo se acota a 20")
    void tamanioMayorAlMaximo() throws Exception {
        devolverEventos();

        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID).with(usuario("ROLE_LECTOR")).param("size", "500"))
                .andExpect(status().isOk());

        assertThat(pageableUsado().getPageSize()).isEqualTo(PaginacionConfig.TAMANIO_PAGINA_MAXIMO);
    }

    @Test
    @DisplayName("un sort del cliente no cambia la respuesta: el orden lo fija el servicio")
    void sortIgnorado() throws Exception {
        devolverEventos();

        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID).with(usuario("ROLE_LECTOR"))
                        .param("sort", "fecha,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tipo").value("ENVIO_STOCK"));
    }

    @Test
    @DisplayName("404 si el neumático no existe o tiene baja lógica")
    void neumaticoInexistente() throws Exception {
        when(historialNeumaticoService.listarEventos(eq(NEUMATICO_MONTADO_PUBLIC_ID), any(Pageable.class)))
                .thenThrow(new EntidadNoEncontradaException("El neumático indicado no existe"));

        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID).with(usuario("ROLE_LECTOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("400 si el identificador no es un UUID, sin llegar al servicio")
    void identificadorInvalido() throws Exception {
        mockMvc.perform(get(EVENTOS, "no-es-uuid").with(usuario("ROLE_LECTOR")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(historialNeumaticoService);
    }

    @Test
    @DisplayName("401 sin token")
    void sinToken() throws Exception {
        mockMvc.perform(get(EVENTOS, NEUMATICO_MONTADO_PUBLIC_ID)).andExpect(status().isUnauthorized());

        verifyNoInteractions(historialNeumaticoService);
    }
}
