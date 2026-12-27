package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.controller;

import java.net.URI;
import java.util.List;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.PaginacionConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.dto.CentroAlmacenamientoListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.dto.CentroAlmacenamientoOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.dto.CentroAlmacenamientoRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.dto.CentroAlmacenamientoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.service.CentroAlmacenamientoService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.OpenApiConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ExceptionInfo;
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
@RequestMapping("/api/v1/centros-almacenamiento")
@RequiredArgsConstructor
@Tag(name = "Centros de almacenamiento", description = "Operaciones relacionadas con los centros de almacenamiento (depósitos) de neumáticos")
public class CentroAlmacenamientoController {

    private final CentroAlmacenamientoService centroAlmacenamientoService;

    @PostMapping
    @PreAuthorize("hasRole('EDITOR')")
    @Operation(
            summary = "Registrar un centro de almacenamiento",
            description = "Da de alta un centro de almacenamiento con nombre y domicilio (obligatorio), sin "
                    + "neumáticos en stock. Si la localidad del domicilio no existe en la provincia, se crea. "
                    + "Solo editores y administradores.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Centro registrado; el header `Location` apunta "
                    + "al recurso creado"),
            @ApiResponse(responseCode = "400", description = "Campos obligatorios faltantes (incluido el "
                    + "domicilio) o con formato inválido",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no es editor ni administrador",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "La provincia del domicilio no existe",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<CentroAlmacenamientoResponseDTO> registrarCentroAlmacenamiento(
            @Valid @RequestBody CentroAlmacenamientoRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        CentroAlmacenamientoResponseDTO creado = centroAlmacenamientoService.registrarCentroAlmacenamiento(request,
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
            summary = "Listar centros de almacenamiento",
            description = "Devuelve los centros activos con su cantidad de neumáticos en stock, ordenados por "
                    + "nombre y sin paginar (son pocos). Lo usa el buscador de neumáticos para filtrar por centro "
                    + "(HU-31). Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de centros (puede estar vacío)"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<List<CentroAlmacenamientoListadoDTO>> listar() {
        return ResponseEntity.ok(centroAlmacenamientoService.listarCentros());
    }

    /** Mismo recurso que {@link #listar()}: con el parámetro {@code page} la respuesta es paginada. */
    @GetMapping(params = "page")
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Listar centros de almacenamiento, paginados",
            description = "Con el parámetro `page`, devuelve una página de centros activos con su cantidad de "
                    + "neumáticos en stock y su domicilio. El orden es fijo (por nombre) y se ignora cualquier "
                    + "`sort`. Tamaño de página 10 por defecto y 20 como máximo. Lo usa el ingreso de un neumático "
                    + "a un centro (HU-39). Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de centros (puede estar vacía)"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<Page<CentroAlmacenamientoOpcionDTO>> listarPaginado(
            @ParameterObject @PageableDefault(size = PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO) Pageable pageable) {
        return ResponseEntity.ok(centroAlmacenamientoService.listarCentrosPaginados(pageable));
    }

    @GetMapping("/auditoria")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            summary = "Consultar la auditoría de centros de almacenamiento",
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
        return ResponseEntity.ok(centroAlmacenamientoService.listarAuditoria(filtro, pageable));
    }

}
