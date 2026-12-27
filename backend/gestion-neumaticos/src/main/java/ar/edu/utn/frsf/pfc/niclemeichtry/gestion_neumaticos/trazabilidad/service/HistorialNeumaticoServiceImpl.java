package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditoresResolver;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditorDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.NeumaticoApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.mapper.EventoNeumaticoMapper;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class HistorialNeumaticoServiceImpl implements HistorialNeumaticoService {

    private final EventoNeumaticoRepository eventoNeumaticoRepository;
    private final NeumaticoApi neumaticoApi;
    private final AuditoresResolver auditoresResolver;
    private final EventoNeumaticoMapper eventoNeumaticoMapper;

    @Override
    @Transactional(readOnly = true)
    public Page<EventoNeumaticoDTO> listarEventos(UUID publicId, Pageable pageable) {
        log.debug("Consultando el historial del neumático {} (página {}, tamaño {})", publicId,
                pageable.getPageNumber(), pageable.getPageSize());
        Long neumaticoId = neumaticoApi.buscarIdActivoPorPublicId(publicId);
        Pageable ordenado = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "fecha").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<EventoNeumatico> pagina = eventoNeumaticoRepository.findByNeumaticoId(neumaticoId, ordenado);

        Set<UUID> firmantes = new LinkedHashSet<>();
        pagina.forEach(evento -> EventoNeumaticoMapper.publicIdDe(evento.getUsuario()).ifPresent(firmantes::add));
        Map<UUID, AuditorDTO> auditores = firmantes.isEmpty()
                ? Map.of()
                : new HashMap<>(auditoresResolver.resolver(firmantes));

        log.debug("Historial del neumático {}: {} eventos en la página", publicId, pagina.getNumberOfElements());
        return pagina.map(evento -> eventoNeumaticoMapper.toDTO(evento, auditores));
    }

}
