package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.MapstructConfig;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.config.NormalizacionTexto;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;

@Mapper(config = MapstructConfig.class, uses = NormalizacionTexto.class)
public interface ServicioReparacionMapper {

    /** Copia los datos del alta, normalizados; los ids los genera la base/Hibernate y el domicilio lo registra common. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "publicId", ignore = true)
    @Mapping(target = "domicilioId", ignore = true)
    @Mapping(target = "cantidadNeumaticosEnReparacion", ignore = true)
    @Mapping(target = "nombre", qualifiedByName = "recortar")
    @Mapping(target = "email", qualifiedByName = "email")
    @Mapping(target = "telefono", qualifiedByName = "opcional")
    ServicioReparacion toEntity(ServicioReparacionRequestDTO servicioReparacionRequestDTO);

    ServicioReparacionListadoDTO toListadoDTO(ServicioReparacion servicio);

    /** Fila del listado paginado; el domicilio llega aparte, resuelto por lote. */
    @Mapping(target = "publicId", source = "servicio.publicId")
    @Mapping(target = "nombre", source = "servicio.nombre")
    @Mapping(target = "cantidadNeumaticosEnReparacion", source = "servicio.cantidadNeumaticosEnReparacion")
    @Mapping(target = "domicilio", source = "domicilio")
    ServicioReparacionOpcionDTO toOpcionDTO(ServicioReparacion servicio, DomicilioResponseDTO domicilio);

    /** El domicilio llega aparte, desde la fachada de common. */
    @Mapping(target = "publicId", source = "servicio.publicId")
    @Mapping(target = "nombre", source = "servicio.nombre")
    @Mapping(target = "email", source = "servicio.email")
    @Mapping(target = "telefono", source = "servicio.telefono")
    @Mapping(target = "cantidadNeumaticosEnReparacion", source = "servicio.cantidadNeumaticosEnReparacion")
    @Mapping(target = "domicilio", source = "domicilio")
    ServicioReparacionResponseDTO toResponseDTO(ServicioReparacion servicio, DomicilioResponseDTO domicilio);

}
