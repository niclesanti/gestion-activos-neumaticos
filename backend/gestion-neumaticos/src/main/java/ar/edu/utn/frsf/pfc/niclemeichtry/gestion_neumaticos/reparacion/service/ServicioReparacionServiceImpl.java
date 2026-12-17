package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.api.DomicilioResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.EnsambladorAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.EspecificacionesAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.OrdenAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadDuplicadaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.mapper.ServicioReparacionMapper;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.repository.ServicioReparacionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class ServicioReparacionServiceImpl implements ServicioReparacionService {

    private static final String MENSAJE_NOMBRE_DUPLICADO = "Ya existe un servicio de reparación con el nombre %s";

    private final EnsambladorAuditoria ensamblador;
    private final ServicioReparacionRepository servicioReparacionRepository;
    private final ServicioReparacionMapper servicioReparacionMapper;
    private final DomicilioApi domicilioApi;

    @Override
    @Transactional
    public ServicioReparacionResponseDTO registrarServicioReparacion(ServicioReparacionRequestDTO request,
            String usuario) {
        // El mapper ya normaliza los textos (recortes, email en minúsculas, opcionales vacíos = null).
        ServicioReparacion servicio = servicioReparacionMapper.toEntity(request);
        String nombre = servicio.getNombre();
        log.debug("Registrando servicio de reparación: usuario={}, nombre={}, conDomicilio={}", usuario, nombre,
                request.domicilio() != null);
        if (servicioReparacionRepository.existsByNombreIgnoreCase(nombre)) {
            log.warn("Alta rechazada: servicio de reparación {} duplicado (usuario {})", nombre, usuario);
            throw new EntidadDuplicadaException(MENSAJE_NOMBRE_DUPLICADO.formatted(nombre));
        }

        // Misma transacción: si el alta del servicio falla, el domicilio se revierte con ella.
        if (request.domicilio() != null) {
            servicio.setDomicilioId(domicilioApi.registrarDomicilio(request.domicilio(), usuario));
        }

        try {
            servicio = servicioReparacionRepository.saveAndFlush(servicio);
        } catch (DataIntegrityViolationException ex) {
            // Otra alta concurrente con el mismo nombre ganó la carrera entre la
            // verificación y el INSERT: el índice único la frena.
            log.warn("Alta rechazada por la base: servicio de reparación {} duplicado (usuario {})", nombre,
                    usuario);
            throw new EntidadDuplicadaException(MENSAJE_NOMBRE_DUPLICADO.formatted(nombre), ex);
        }
        log.info("Servicio de reparación {} registrado por {}", servicio.getPublicId(), usuario);

        DomicilioResponseDTO domicilio = servicio.getDomicilioId() == null
                ? null
                : domicilioApi.buscarDomicilio(servicio.getDomicilioId()).orElse(null);
        return servicioReparacionMapper.toResponseDTO(servicio, domicilio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioReparacionListadoDTO> listarServicios() {
        List<ServicioReparacionListadoDTO> servicios = servicioReparacionRepository
                .findAllByDeletedAtIsNullOrderByNombreAsc().stream()
                .map(servicioReparacionMapper::toListadoDTO)
                .toList();
        log.debug("Servicios de reparación listados: {}", servicios.size());
        return servicios;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ServicioReparacionOpcionDTO> listarServiciosPaginados(Pageable pageable) {
        log.debug("Listando servicios de reparación (página {}, tamaño {})", pageable.getPageNumber(),
                pageable.getPageSize());
        Pageable ordenado = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by("nombre", "id"));
        Page<ServicioReparacion> pagina = servicioReparacionRepository.findByDeletedAtIsNull(ordenado);
        // El domicilio es opcional en un servicio: solo se piden los que lo tienen.
        Map<Long, DomicilioResponseDTO> domicilios = domicilioApi.buscarDomicilios(
                pagina.stream().map(ServicioReparacion::getDomicilioId).filter(Objects::nonNull).toList());
        log.debug("Servicios de reparación listados: {} de {}", pagina.getNumberOfElements(),
                pagina.getTotalElements());
        return pagina.map(servicio -> servicioReparacionMapper.toOpcionDTO(servicio,
                servicio.getDomicilioId() == null ? null : domicilios.get(servicio.getDomicilioId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RegistroAuditoriaDTO> listarAuditoria(FiltroAuditoria filtro, Pageable pageable) {
        log.debug("Consultando auditoría de servicios de reparación: filtro={}, pageable={}", filtro, pageable);
        Specification<ServicioReparacion> especificacion = EspecificacionesAuditoria.<ServicioReparacion>de(filtro)
                .and(EspecificacionesAuditoria.contiene(filtro.q(), "nombre"));
        Page<ServicioReparacion> pagina = servicioReparacionRepository.findAll(especificacion, OrdenAuditoria.validar(pageable));
        return ensamblador.ensamblar(pagina, ServicioReparacion::getPublicId, ServicioReparacion::getNombre);
    }

}
