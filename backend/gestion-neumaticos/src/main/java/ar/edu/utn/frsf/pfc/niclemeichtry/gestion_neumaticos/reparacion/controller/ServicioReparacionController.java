package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.PaginacionConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.OpenApiConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ExceptionInfo;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.NeumaticoEnReparacionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service.ServicioReparacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/servicios-reparacion")
@RequiredArgsConstructor
@Tag(name = "Servicios de reparación", description = "Operaciones relacionadas con los servicios de reparación y gomerías externas")
public class ServicioReparacionController {

    private final ServicioReparacionService servicioReparacionService;

    @PostMapping
    @PreAuthorize("hasRole('EDITOR')")
    @Operation(
            summary = "Registrar un servicio de reparación",
            description = "Da de alta un servicio de reparación o gomería con nombre (único, sin distinguir "
                    + "mayúsculas) y, opcionalmente, email, teléfono y domicilio. Si la localidad del domicilio no "
                    + "existe en la provincia, se crea. Solo editores y administradores.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Servicio registrado; el header `Location` apunta "
                    + "al recurso creado"),
            @ApiResponse(responseCode = "400", description = "Campos obligatorios faltantes o con formato inválido",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no es editor ni administrador",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "La provincia del domicilio no existe",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un servicio de reparación con ese nombre",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<ServicioReparacionResponseDTO> registrarServicioReparacion(
            @Valid @RequestBody ServicioReparacionRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        ServicioReparacionResponseDTO creado = servicioReparacionService.registrarServicioReparacion(request,
                jwt.getSubject());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{publicId}")
                .buildAndExpand(creado.publicId())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @GetMapping
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Listar servicios de reparación",
            description = "Devuelve los servicios activos con su cantidad de neumáticos en reparación, ordenados "
                    + "por nombre y sin paginar, sin domicilio. El envío de un neumático a reparación "
                    + "(HU-36) usa la versión paginada (`page`). Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de servicios (puede estar vacío)"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<List<ServicioReparacionListadoDTO>> listar() {
        return ResponseEntity.ok(servicioReparacionService.listarServicios());
    }

    /** Mismo recurso que {@link #listar()}: con el parámetro {@code page} la respuesta es paginada. */
    @GetMapping(params = "page")
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Listar servicios de reparación, paginados",
            description = "Con el parámetro `page`, devuelve una página de servicios activos con su cantidad de "
                    + "neumáticos en reparación y su domicilio (si lo tienen). El orden es fijo (por nombre) y se "
                    + "ignora cualquier `sort`. Tamaño de página 10 por defecto y 20 como máximo. Lo usa el envío "
                    + "de un neumático a reparación (HU-36). Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de servicios (puede estar vacía)"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<Page<ServicioReparacionOpcionDTO>> listarPaginado(
            @ParameterObject @PageableDefault(size = PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO) Pageable pageable) {
        return ResponseEntity.ok(servicioReparacionService.listarServiciosPaginados(pageable));
    }

    @GetMapping("/{publicId}/neumaticos")
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Auditar los neumáticos en reparación de un servicio",
            description = "Devuelve, paginados, los neumáticos que están en reparación en el servicio (HU-37), con "
                    + "número de serie, marca, estado técnico y el tipo de reparación y la fecha del último envío "
                    + "(vacíos mientras el evento del historial no se registró). El total de la página es la "
                    + "cantidad de neumáticos. Se ordena por `numeroSerie` (por defecto) o `fechaEnvio` "
                    + "(`sort=fechaEnvio,desc`); otro campo responde 400. Tamaño 10 por defecto y 20 como máximo. "
                    + "Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de neumáticos en reparación (puede estar vacía)"),
            @ApiResponse(responseCode = "400", description = "Orden no permitido",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "El servicio no existe o está dado de baja",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<Page<NeumaticoEnReparacionDTO>> listarNeumaticosEnReparacion(
            @PathVariable UUID publicId,
            @ParameterObject @PageableDefault(size = PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO) Pageable pageable) {
        return ResponseEntity.ok(servicioReparacionService.listarNeumaticosEnReparacion(publicId, pageable));
    }

    @GetMapping("/auditoria")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            summary = "Consultar la auditoría de servicios de reparación",
            description = "Lista, paginada, la ficha de auditoría de cada registro: quién y cuándo lo creó, lo "
                    + "modificó por última vez y lo dio de baja (HU-43). Solo lectura y solo para administradores. "
                    + "Se puede ordenar por `createdAt`, `updatedAt` o `deletedAt`.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de fichas de auditoría"),
            @ApiResponse(responseCode = "400", description = "Filtro u orden inválido",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no es administrador",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<Page<RegistroAuditoriaDTO>> listarAuditoria(
            @ParameterObject FiltroAuditoria filtro,
            @ParameterObject @PageableDefault(size = PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(servicioReparacionService.listarAuditoria(filtro, pageable));
    }

}
