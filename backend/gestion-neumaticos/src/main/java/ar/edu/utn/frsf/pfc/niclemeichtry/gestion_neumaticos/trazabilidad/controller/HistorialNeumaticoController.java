package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.controller;

import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.OpenApiConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.PaginacionConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ExceptionInfo;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service.HistorialNeumaticoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/neumaticos")
@RequiredArgsConstructor
@Tag(name = "Trazabilidad", description = "Historial de eventos de los neumáticos")
public class HistorialNeumaticoController {

    private final HistorialNeumaticoService historialNeumaticoService;

    @GetMapping("/{publicId}/eventos")
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Consultar el historial de un neumático",
            description = "Lista, paginados, los eventos de trazabilidad de un neumático activo (HU-33), del más "
                    + "reciente al más antiguo; el orden es fijo y se ignora cualquier `sort`. Cada evento trae "
                    + "solo los datos de su tipo (compra: proveedor; asignación: unidad, posición y conductor, si "
                    + "corresponde; desasignación: unidad y posición; ingreso a stock: centro de almacenamiento) y quién "
                    + "lo registró. Tamaño de página 10 por "
                    + "defecto y 20 como máximo. Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de eventos (puede estar vacía)"),
            @ApiResponse(responseCode = "400", description = "El identificador no es un UUID",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "El neumático no existe o está dado de baja",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<Page<EventoNeumaticoDTO>> listarEventos(@PathVariable UUID publicId,
            @ParameterObject @PageableDefault(size = PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO) Pageable pageable) {
        return ResponseEntity.ok(historialNeumaticoService.listarEventos(publicId, pageable));
    }

}
