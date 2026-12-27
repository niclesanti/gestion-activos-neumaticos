package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.mapper;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.SubclassMapping;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditorDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.MapstructConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoAsignacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoCompra;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoDesasignacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoStock;

/**
 * Un método por subtipo de evento: agregar un tipo es sumar su {@code @SubclassMapping} y su método. Un subtipo
 * sin método propio se mapea con los datos comunes.
 */
@Mapper(config = MapstructConfig.class)
public interface EventoNeumaticoMapper {

    @SubclassMapping(source = EventoCompra.class, target = EventoNeumaticoDTO.class)
    @SubclassMapping(source = EventoAsignacion.class, target = EventoNeumaticoDTO.class)
    @SubclassMapping(source = EventoDesasignacion.class, target = EventoNeumaticoDTO.class)
    @SubclassMapping(source = EventoStock.class, target = EventoNeumaticoDTO.class)
    @SubclassMapping(source = EventoEnvioReparacion.class, target = EventoNeumaticoDTO.class)
    @Mapping(target = "registradoPor", source = "usuario", qualifiedByName = "auditor")
    EventoNeumaticoDTO toDTO(EventoNeumatico evento, @Context Map<UUID, AuditorDTO> auditores);

    @Mapping(target = "proveedor", source = "nombreProveedor")
    @Mapping(target = "registradoPor", source = "usuario", qualifiedByName = "auditor")
    EventoNeumaticoDTO toDTO(EventoCompra evento, @Context Map<UUID, AuditorDTO> auditores);

    @Mapping(target = "unidad", source = "patenteUnidad")
    @Mapping(target = "posicion", source = "posicionSlot")
    @Mapping(target = "conductor", source = "nombreConductor")
    @Mapping(target = "registradoPor", source = "usuario", qualifiedByName = "auditor")
    EventoNeumaticoDTO toDTO(EventoAsignacion evento, @Context Map<UUID, AuditorDTO> auditores);

    @Mapping(target = "unidad", source = "patenteUnidad")
    @Mapping(target = "posicion", source = "posicionSlot")
    @Mapping(target = "registradoPor", source = "usuario", qualifiedByName = "auditor")
    EventoNeumaticoDTO toDTO(EventoDesasignacion evento, @Context Map<UUID, AuditorDTO> auditores);

    @Mapping(target = "centroAlmacenamiento", source = "nombreCentroAlmacenamiento")
    @Mapping(target = "registradoPor", source = "usuario", qualifiedByName = "auditor")
    EventoNeumaticoDTO toDTO(EventoStock evento, @Context Map<UUID, AuditorDTO> auditores);

    @Mapping(target = "servicioReparacion", source = "nombreServicioReparacion")
    @Mapping(target = "registradoPor", source = "usuario", qualifiedByName = "auditor")
    EventoNeumaticoDTO toDTO(EventoEnvioReparacion evento, @Context Map<UUID, AuditorDTO> auditores);

    @Named("auditor")
    default AuditorDTO auditor(String usuario, @Context Map<UUID, AuditorDTO> auditores) {
        return publicIdDe(usuario)
                .map(id -> auditores.getOrDefault(id, AuditorDTO.desconocido(id)))
                .orElse(null);
    }

    /** El usuario del evento es el {@code publicId} del firmante; vacío si el texto guardado no lo es. */
    static Optional<UUID> publicIdDe(String usuario) {
        try {
            return Optional.of(UUID.fromString(usuario));
        } catch (IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }

}
