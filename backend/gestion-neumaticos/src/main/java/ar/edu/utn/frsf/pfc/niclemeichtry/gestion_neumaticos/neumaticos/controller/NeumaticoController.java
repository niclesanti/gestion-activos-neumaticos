package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.controller;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.PaginacionConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.OpenApiConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ExceptionInfo;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.EnvioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.IngresoCentroRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.MarcaNeumaticoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoDetalleDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.EstadoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.SituacionOperativa;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.service.NeumaticoService;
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
@RequestMapping("/api/v1/neumaticos")
@RequiredArgsConstructor
@Tag(name = "Neumáticos", description = "Operaciones relacionadas con los neumáticos")
public class NeumaticoController {

    private final NeumaticoService neumaticoService;

    @PostMapping
    @PreAuthorize("hasRole('EDITOR')")
    @Operation(
            summary = "Registrar un neumático",
            description = "Da de alta un neumático (HU-11). Queda en espera de que se opere con él. El número de "
                    + "serie es opcional, único y no se puede modificar después. Si el estado es `NUEVO`, el "
                    + "kilometraje debe ser 0, no puede tener recapados y se registra de forma asíncrona el evento "
                    + "de compra en la trazabilidad (con el proveedor, si se indica). Solo editores y administradores.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Neumático registrado; el header `Location` apunta "
                    + "al recurso creado"),
            @ApiResponse(responseCode = "400", description = "Campos obligatorios faltantes, con formato inválido "
                    + "o que violan una regla del alta",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no es editor ni administrador",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "La marca o el proveedor indicados no existen",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un neumático con ese número de serie",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<NeumaticoResponseDTO> registrarNeumatico(
            @Valid @RequestBody NeumaticoRequestDTO neumaticoRequestDTO,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        NeumaticoResponseDTO creado = neumaticoService.registrarNeumatico(neumaticoRequestDTO, jwt.getSubject());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{publicId}")
                .buildAndExpand(creado.publicId())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @GetMapping
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Buscar neumáticos",
            description = "Lista, paginados, los neumáticos activos (sin baja y ni estado ni situación `DE_BAJA`) "
                    + "que cumplan todos los filtros indicados (HU-28). `numeroSerie` coincide por contenido y sin "
                    + "distinguir mayúsculas; `marcaId` es el id de `/marcas`; `estado` filtra por un solo valor; "
                    + "`situacion` se puede repetir y trae los que tengan cualquiera de ellas; `centro` es el "
                    + "`publicId` de un centro de almacenamiento (uno inexistente devuelve una página vacía). Cada "
                    + "fila trae el nombre del centro si está en stock. Sin filtros devuelve todos los activos. "
                    + "Tamaño de página 10 por defecto y 20 como máximo; solo se ordena por `numeroSerie` "
                    + "(ascendente por defecto). Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de neumáticos (puede estar vacía)"),
            @ApiResponse(responseCode = "400", description = "Orden por un campo no permitido o filtro con tipo inválido",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<Page<NeumaticoListadoDTO>> buscar(
            @Parameter(description = "Número de serie completo o parcial") @RequestParam(required = false) String numeroSerie,
            @Parameter(description = "Id de la marca (de `/marcas`)") @RequestParam(required = false) Long marcaId,
            @Parameter(description = "Estado técnico") @RequestParam(required = false) EstadoNeumatico estado,
            @Parameter(description = "Situación operativa vigente; repetible (cualquiera de ellas)") @RequestParam(required = false) List<SituacionOperativa> situacion,
            @Parameter(description = "Identificador público del centro de almacenamiento") @RequestParam(required = false) UUID centro,
            @ParameterObject @PageableDefault(size = PaginacionConfig.TAMANIO_PAGINA_POR_DEFECTO, sort = "numeroSerie") Pageable pageable) {
        return ResponseEntity.ok(neumaticoService.buscar(numeroSerie, marcaId, estado, situacion, centro, pageable));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Consultar la ficha de un neumático",
            description = "Devuelve los datos técnicos del neumático, su situación operativa vigente y su "
                    + "ubicación: unidad y posición si está montado, centro de almacenamiento si está en stock o "
                    + "servicio de reparación si está en reparación (en espera o de baja no tiene). Un neumático "
                    + "de baja operativa se devuelve; uno con baja lógica se comporta como inexistente (HU-14). "
                    + "Cualquier nivel de acceso.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha del neumático"),
            @ApiResponse(responseCode = "400", description = "El identificador no es un UUID",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "El neumático no existe o tiene baja lógica",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<NeumaticoDetalleDTO> obtenerDetalle(@PathVariable UUID publicId) {
        return ResponseEntity.ok(neumaticoService.obtenerDetalle(publicId));
    }

    @PutMapping("/{publicId}/centro-almacenamiento")
    @PreAuthorize("hasRole('EDITOR')")
    @Operation(
            summary = "Ingresar un neumático a un centro de almacenamiento",
            description = "Registra el ingreso del neumático al stock del centro indicado (HU-39): lo deja en "
                    + "stock en ese centro, suma uno a su inventario y registra el evento de stock en la "
                    + "trazabilidad. Sirve para un neumático en espera y para trasladar uno que ya está en "
                    + "stock de otro centro (resta uno al de origen). Devuelve la ficha actualizada. Solo "
                    + "editores y administradores.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha del neumático ya en el centro"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido o centro no indicado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no es editor ni administrador",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "El neumático o el centro no existen, o tienen baja",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "409", description = "El neumático está montado, en reparación o de baja, "
                    + "o ya está en ese centro",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<NeumaticoDetalleDTO> ingresarACentro(@PathVariable UUID publicId,
            @Valid @RequestBody IngresoCentroRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(neumaticoService.ingresarACentro(publicId, request.centroPublicId(),
                jwt.getSubject()));
    }

    @PutMapping("/{publicId}/servicio-reparacion")
    @PreAuthorize("hasRole('EDITOR')")
    @Operation(
            summary = "Enviar un neumático a un servicio de reparación",
            description = "Registra el envío del neumático al servicio indicado (HU-36), con el tipo de "
                    + "reparación pedido y un comentario opcional: lo deja en reparación en ese servicio, "
                    + "suma uno a sus neumáticos en reparación, lo descuenta del centro si estaba en stock y "
                    + "registra el evento de envío en la trazabilidad. No cambia su estado técnico. Un "
                    + "neumático montado hay que desmontarlo primero. Devuelve la ficha actualizada. Solo "
                    + "editores y administradores.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha del neumático ya en el servicio"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido, servicio no indicado o "
                    + "tipo de reparación faltante o desconocido",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no es editor ni administrador",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "404", description = "El neumático o el servicio no existen, o tienen baja",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class))),
            @ApiResponse(responseCode = "409", description = "El neumático está montado, ya en reparación o de baja",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<NeumaticoDetalleDTO> enviarAReparacion(@PathVariable UUID publicId,
            @Valid @RequestBody EnvioReparacionRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(neumaticoService.enviarAReparacion(publicId, request.servicioPublicId(),
                request.tipoReparacion(), request.comentario(), jwt.getSubject()));
    }

    @GetMapping("/marcas")
    @PreAuthorize("hasRole('LECTOR')")
    @Operation(
            summary = "Listar marcas de neumáticos",
            description = "Devuelve las marcas disponibles, ordenadas por nombre. Las marcas solo se cargan por "
                    + "migraciones: no hay alta ni modificación por la API.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de marcas"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado o revocado",
                    content = @Content(schema = @Schema(implementation = ExceptionInfo.class)))
    })
    public ResponseEntity<List<MarcaNeumaticoResponseDTO>> listarMarcas() {
        return ResponseEntity.ok(neumaticoService.listarMarcas());
    }

    @GetMapping("/auditoria")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            summary = "Consultar la auditoría de neumáticos",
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
        return ResponseEntity.ok(neumaticoService.listarAuditoria(filtro, pageable));
    }

}
