package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.controller;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_REPARACION_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilio;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.domicilioResponse;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionListado;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionOpcion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionRequest;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.servicioReparacionResponse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.restdocs.headers.HeaderDocumentation.headerWithName;
import static org.springframework.restdocs.headers.HeaderDocumentation.responseHeaders;
import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.document;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.requestFields;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.queryParameters;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restdocs.test.autoconfigure.AutoConfigureRestDocs;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.restdocs.payload.JsonFieldType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.CorsConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.PaginacionConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadDuplicadaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service.ServicioReparacionService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.NivelAccesoVigente;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.SecurityConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.web.JsonSecurityErrorHandler;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(ServicioReparacionController.class)
@Import({ SecurityConfig.class, JsonSecurityErrorHandler.class, CorsConfig.class, PaginacionConfig.class })
@AutoConfigureRestDocs
class ServicioReparacionControllerTest {

    private static final String SERVICIOS = "/api/v1/servicios-reparacion";
    private static final UUID USUARIO = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private JsonMapper jsonMapper;
    @MockitoBean private ServicioReparacionService servicioReparacionService;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private NivelAccesoVigente nivelAccesoVigente;

    private String json(Object body) {
        return jsonMapper.writeValueAsString(body);
    }

    private static RequestPostProcessor usuario(String nivel) {
        return jwt().jwt(j -> j.subject(USUARIO.toString())).authorities(new SimpleGrantedAuthority(nivel));
    }

    @ParameterizedTest
    @ValueSource(strings = { "ROLE_LECTOR", "ROLE_EDITOR", "ROLE_ADMINISTRADOR" })
    @DisplayName("200 con los servicios activos y su carga, sin ids internos, para cualquier nivel")
    void lista(String nivel) throws Exception {
        when(servicioReparacionService.listarServicios()).thenReturn(List.of(servicioReparacionListado()));

        mockMvc.perform(get(SERVICIOS).with(usuario(nivel)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].publicId").value(SERVICIO_REPARACION_PUBLIC_ID.toString()))
                .andExpect(jsonPath("$[0].nombre").value("Gomería Del Centro"))
                .andExpect(jsonPath("$[0].cantidadNeumaticosEnReparacion").value(2))
                .andExpect(jsonPath("$[0].id").doesNotExist())
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andDo(document("servicio-reparacion-listar",
                        preprocessRequest(prettyPrint()),
                        preprocessResponse(prettyPrint()),
                        responseFields(
                                fieldWithPath("[].publicId").description("Identificador público"),
                                fieldWithPath("[].nombre").description("Nombre"),
                                fieldWithPath("[].cantidadNeumaticosEnReparacion")
                                        .description("Neumáticos derivados hoy al servicio"))));
    }

    @Test
    @DisplayName("GET sin `page` (aun con otros parámetros): sigue siendo la lista completa, sin paginar")
    void sinPageNoCambiaElListado() throws Exception {
        when(servicioReparacionService.listarServicios()).thenReturn(List.of(servicioReparacionListado()));

        mockMvc.perform(get(SERVICIOS).with(usuario("ROLE_LECTOR")).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].domicilio").doesNotExist())
                .andExpect(jsonPath("$.content").doesNotExist());

        verify(servicioReparacionService, never()).listarServiciosPaginados(any(Pageable.class));
    }

    private void devolverPagina(ServicioReparacion servicio, DomicilioResponseDTO domicilio) {
        when(servicioReparacionService.listarServiciosPaginados(any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(servicioReparacionOpcion(servicio, domicilio)), PageRequest.of(0, 10), 1));
    }

    private Pageable pageableUsado() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(servicioReparacionService).listarServiciosPaginados(pageable.capture());
        return pageable.getValue();
    }

    @ParameterizedTest
    @ValueSource(strings = { "ROLE_LECTOR", "ROLE_EDITOR", "ROLE_ADMINISTRADOR" })
    @DisplayName("GET ?page: 200 para cualquier nivel")
    void listaPaginadaCualquierNivel(String nivel) throws Exception {
        devolverPagina(servicioReparacion(servicioReparacionRequest()), null);

        mockMvc.perform(get(SERVICIOS).with(usuario(nivel)).param("page", "0")).andExpect(status().isOk());

        assertThat(pageableUsado().getPageSize()).isEqualTo(PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO);
    }

    @Test
    @DisplayName("GET ?page: página de servicios con carga y domicilio, sin ids internos")
    void listaPaginada() throws Exception {
        devolverPagina(servicioReparacion(servicioReparacionRequest()),
                domicilioResponse(domicilio(servicioReparacionRequest().domicilio())));

        mockMvc.perform(get(SERVICIOS).with(usuario("ROLE_LECTOR")).param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].publicId").value(SERVICIO_REPARACION_PUBLIC_ID.toString()))
                .andExpect(jsonPath("$.content[0].nombre").value("Gomería Del Centro"))
                .andExpect(jsonPath("$.content[0].cantidadNeumaticosEnReparacion").value(0))
                .andExpect(jsonPath("$.content[0].domicilio.calle").isNotEmpty())
                .andExpect(jsonPath("$.content[0].domicilio.localidad").isNotEmpty())
                .andExpect(jsonPath("$.content[0].id").doesNotExist())
                .andExpect(jsonPath("$.content[0].domicilioId").doesNotExist())
                .andExpect(jsonPath("$.content[0].email").doesNotExist())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andDo(document("servicios-reparacion-listar-paginado",
                        preprocessRequest(prettyPrint()),
                        preprocessResponse(prettyPrint()),
                        queryParameters(
                                parameterWithName("page").description("Página, desde 0"),
                                parameterWithName("size").description("Tamaño de página (10 por defecto, máximo 20)")),
                        responseFields(
                                fieldWithPath("content[].publicId").description("Identificador público"),
                                fieldWithPath("content[].nombre").description("Nombre del servicio"),
                                fieldWithPath("content[].cantidadNeumaticosEnReparacion")
                                        .description("Neumáticos derivados hoy al servicio"),
                                fieldWithPath("content[].domicilio.calle").description("Calle"),
                                fieldWithPath("content[].domicilio.altura").description("Altura"),
                                fieldWithPath("content[].domicilio.piso").description("Piso").optional()
                                        .type(JsonFieldType.STRING),
                                fieldWithPath("content[].domicilio.departamento").description("Departamento").optional()
                                        .type(JsonFieldType.STRING),
                                fieldWithPath("content[].domicilio.localidad").description("Localidad"),
                                fieldWithPath("content[].domicilio.codigoPostal").description("Código postal").optional()
                                        .type(JsonFieldType.STRING),
                                fieldWithPath("content[].domicilio.provinciaId").description("Id de la provincia"),
                                fieldWithPath("content[].domicilio.provincia").description("Nombre de la provincia"),
                                fieldWithPath("page.size").description("Tamaño de página"),
                                fieldWithPath("page.number").description("Número de página, desde 0"),
                                fieldWithPath("page.totalElements").description("Total de servicios activos"),
                                fieldWithPath("page.totalPages").description("Total de páginas"))));

        assertThat(pageableUsado().getPageSize()).isEqualTo(5);
    }

    @Test
    @DisplayName("GET ?page: un servicio sin domicilio sale con domicilio nulo")
    void listaPaginadaSinDomicilio() throws Exception {
        devolverPagina(servicioReparacion(servicioReparacionRequest("Gomería Sin Datos", null, null, null)), null);

        mockMvc.perform(get(SERVICIOS).with(usuario("ROLE_LECTOR")).param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].domicilio").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    @DisplayName("GET ?page: un tamaño mayor al máximo se acota")
    void listaPaginadaTamanioMaximo() throws Exception {
        devolverPagina(servicioReparacion(servicioReparacionRequest()), null);

        mockMvc.perform(get(SERVICIOS).with(usuario("ROLE_LECTOR")).param("page", "0").param("size", "500"))
                .andExpect(status().isOk());

        assertThat(pageableUsado().getPageSize()).isEqualTo(PaginacionConfig.TAMANIO_PAGINA_MAXIMO);
    }

    @Test
    @DisplayName("GET ?page: 401 sin token")
    void listarPaginadoSinToken() throws Exception {
        mockMvc.perform(get(SERVICIOS).param("page", "0")).andExpect(status().isUnauthorized());

        verifyNoInteractions(servicioReparacionService);
    }

    @Test
    @DisplayName("401 al listar sin token")
    void listaSinToken() throws Exception {
        mockMvc.perform(get(SERVICIOS)).andExpect(status().isUnauthorized());

        verifyNoInteractions(servicioReparacionService);
    }

    @Test
    @DisplayName("201 con el servicio y su domicilio, sin ids internos; el usuario es el sub del token")
    void registraConEditor() throws Exception {
        ServicioReparacionRequestDTO request = servicioReparacionRequest();
        ServicioReparacion servicio = servicioReparacion(request);
        when(servicioReparacionService.registrarServicioReparacion(request, USUARIO.toString()))
                .thenReturn(servicioReparacionResponse(servicio, domicilioResponse(domicilio(request.domicilio()))));

        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value(SERVICIO_REPARACION_PUBLIC_ID.toString()))
                .andExpect(header().string(HttpHeaders.LOCATION,
                        endsWith("/api/v1/servicios-reparacion/" + SERVICIO_REPARACION_PUBLIC_ID)))
                .andExpect(jsonPath("$.nombre").value("Gomería Del Centro"))
                .andExpect(jsonPath("$.cantidadNeumaticosEnReparacion").value(0))
                .andExpect(jsonPath("$.domicilio.localidad").value("Santa Fe"))
                .andExpect(jsonPath("$.domicilio.provincia").value("Santa Fe"))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.domicilioId").doesNotExist())
                .andExpect(jsonPath("$.domicilio.id").doesNotExist())
                .andDo(document("servicio-reparacion-registrar",
                        preprocessRequest(prettyPrint()),
                        preprocessResponse(prettyPrint()),
                        responseHeaders(
                                headerWithName(HttpHeaders.LOCATION).description("URL del servicio creado")),
                        requestFields(
                                fieldWithPath("nombre").description("Nombre (hasta 150 caracteres, único sin "
                                        + "distinguir mayúsculas)"),
                                fieldWithPath("email").description("Email de contacto (opcional)").optional(),
                                fieldWithPath("telefono").description("Teléfono de contacto: dígitos, espacios, "
                                        + "+, -, ( y ) (opcional)").optional(),
                                fieldWithPath("domicilio").description("Domicilio (opcional)").optional(),
                                fieldWithPath("domicilio.calle").description("Calle (hasta 100 caracteres)"),
                                fieldWithPath("domicilio.altura").description("Altura (hasta 10 caracteres)"),
                                fieldWithPath("domicilio.piso").description("Piso (opcional)").optional(),
                                fieldWithPath("domicilio.departamento").description("Departamento (opcional)")
                                        .optional(),
                                fieldWithPath("domicilio.provinciaId").description("Id de la provincia "
                                        + "(GET /api/v1/provincias)"),
                                fieldWithPath("domicilio.localidad").description("Localidad: si no existe en la "
                                        + "provincia, se crea"),
                                fieldWithPath("domicilio.codigoPostal").description("Código postal: 4 dígitos o "
                                        + "CPA (opcional)").optional()),
                        responseFields(
                                fieldWithPath("publicId").description("Identificador público"),
                                fieldWithPath("nombre").description("Nombre"),
                                fieldWithPath("email").description("Email normalizado").optional(),
                                fieldWithPath("telefono").description("Teléfono").optional(),
                                fieldWithPath("cantidadNeumaticosEnReparacion")
                                        .description("Neumáticos derivados hoy al servicio (0 al registrarlo)"),
                                fieldWithPath("domicilio").description("Domicilio, o null").optional(),
                                fieldWithPath("domicilio.calle").description("Calle"),
                                fieldWithPath("domicilio.altura").description("Altura"),
                                fieldWithPath("domicilio.piso").description("Piso").optional(),
                                fieldWithPath("domicilio.departamento").description("Departamento").optional(),
                                fieldWithPath("domicilio.localidad").description("Localidad"),
                                fieldWithPath("domicilio.codigoPostal").description("Código postal").optional(),
                                fieldWithPath("domicilio.provinciaId").description("Id de la provincia"),
                                fieldWithPath("domicilio.provincia").description("Nombre de la provincia"))));
    }

    @Test
    @DisplayName("el administrador también puede registrar")
    void registraConAdministrador() throws Exception {
        ServicioReparacionRequestDTO request = servicioReparacionRequest("Gomería Sur", null, null, null);
        when(servicioReparacionService.registrarServicioReparacion(eq(request), anyString()))
                .thenReturn(servicioReparacionResponse(servicioReparacion(request), null));

        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.domicilio").doesNotExist());
    }

    @Test
    @DisplayName("403 para el lector, sin llegar al servicio")
    void lectorNoRegistra() throws Exception {
        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_LECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(servicioReparacionRequest())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(servicioReparacionService);
    }

    @Test
    @DisplayName("401 sin token")
    void sinToken() throws Exception {
        mockMvc.perform(post(SERVICIOS).contentType(MediaType.APPLICATION_JSON)
                        .content(json(servicioReparacionRequest())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(servicioReparacionService);
    }

    @Test
    @DisplayName("400 sin nombre")
    void sinNombre() throws Exception {
        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("nombre: es obligatorio")));

        verifyNoInteractions(servicioReparacionService);
    }

    @Test
    @DisplayName("400 con un domicilio incompleto, validado en cascada")
    void domicilioIncompleto() throws Exception {
        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Gomería Sur\",\"domicilio\":{\"calle\":\"Belgrano\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(allOf(
                        containsString("domicilio.altura: es obligatoria"),
                        containsString("domicilio.provinciaId: es obligatoria"),
                        containsString("domicilio.localidad: es obligatoria"))));

        verifyNoInteractions(servicioReparacionService);
    }

    @Test
    @DisplayName("404 si la provincia del domicilio no existe")
    void provinciaInexistente() throws Exception {
        when(servicioReparacionService.registrarServicioReparacion(any(), anyString()))
                .thenThrow(new EntidadNoEncontradaException("La provincia indicada no existe"));

        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(servicioReparacionRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("La provincia indicada no existe"));
    }

    @Test
    @DisplayName("409 si el nombre ya existe")
    void duplicado() throws Exception {
        when(servicioReparacionService.registrarServicioReparacion(any(), anyString()))
                .thenThrow(new EntidadDuplicadaException(
                        "Ya existe un servicio de reparación con el nombre Gomería Sur"));

        mockMvc.perform(post(SERVICIOS).with(usuario("ROLE_EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(servicioReparacionRequest())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Ya existe un servicio de reparación con el nombre Gomería Sur"));
    }

}
