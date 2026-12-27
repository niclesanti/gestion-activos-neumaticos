package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.domain.entity.CentroAlmacenamiento;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.almacenamiento.repository.CentroAlmacenamientoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.CentroStockDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.StockCentroAlmacenamiento;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Stock de los centros de almacenamiento, para el módulo de neumáticos (puerto de su API). */
@Service
@Slf4j
@RequiredArgsConstructor
public class StockCentroAlmacenamientoImpl implements StockCentroAlmacenamiento {

    private static final String MENSAJE_CENTRO_INEXISTENTE = "El centro de almacenamiento indicado no existe";

    private final CentroAlmacenamientoRepository centroRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> buscarIdPorPublicId(UUID publicId) {
        log.debug("Buscando el id del centro de almacenamiento {}", publicId);
        return centroRepository.findByPublicId(publicId).map(CentroAlmacenamiento::getId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> buscarNombresPorIds(Collection<Long> ids) {
        log.debug("Buscando nombres de centros de almacenamiento por lote: {} ids", ids.size());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return centroRepository.findAllByIdIn(ids).stream()
                .collect(Collectors.toMap(CentroAlmacenamiento::getId, CentroAlmacenamiento::getNombre));
    }

    @Override
    @Transactional
    public void retirarNeumatico(Long centroId) {
        log.debug("Retirando un neumático del stock del centro {}", centroId);
        CentroAlmacenamiento centro = centroRepository.findParaActualizarById(centroId)
                .orElseThrow(() -> {
                    log.warn("Retiro de stock rechazado: el centro {} no existe", centroId);
                    return new EntidadNoEncontradaException("El centro de almacenamiento del neumático no existe");
                });
        centro.removerNeumaticoStock();
        log.info("Centro de almacenamiento {} con un neumático menos en stock (quedan {})", centro.getPublicId(),
                centro.getCantidadNeumaticosEnStock());
    }

    @Override
    @Transactional
    public CentroStockDTO ingresarNeumatico(Long destinoId, Long origenId) {
        log.debug("Ingresando un neumático al stock del centro {} (origen {})", destinoId, origenId);
        // Orden de id ascendente: dos traslados cruzados toman los bloqueos en el mismo orden.
        Map<Long, CentroAlmacenamiento> bloqueados = new HashMap<>();
        Stream.of(destinoId, origenId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(id -> bloqueados.put(id, bloquear(id)));
        CentroAlmacenamiento destino = bloqueados.get(destinoId);
        if (destino.isDadoDeBaja()) {
            log.warn("Ingreso de stock rechazado: el centro {} está dado de baja", destino.getPublicId());
            throw new EntidadNoEncontradaException(MENSAJE_CENTRO_INEXISTENTE);
        }
        if (origenId != null) {
            bloqueados.get(origenId).removerNeumaticoStock();
        }
        destino.agregarNeumaticoStock();
        log.info("Centro de almacenamiento {} con un neumático más en stock (quedan {}, origen {})",
                destino.getPublicId(), destino.getCantidadNeumaticosEnStock(), origenId);
        return new CentroStockDTO(destino.getId(), destino.getNombre());
    }

    private CentroAlmacenamiento bloquear(Long id) {
        return centroRepository.findParaActualizarById(id)
                .orElseThrow(() -> {
                    log.warn("Ingreso de stock rechazado: el centro {} no existe", id);
                    return new EntidadNoEncontradaException(MENSAJE_CENTRO_INEXISTENTE);
                });
    }

}
