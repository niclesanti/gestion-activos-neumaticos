package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api.EnvioReparacionApi;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.api.EnvioReparacionResumenDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.repository.EventoNeumaticoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class EnvioReparacionApiImpl implements EnvioReparacionApi {

    private final EventoNeumaticoRepository eventoNeumaticoRepository;

    @Override
    @Transactional(readOnly = true)
    public Map<Long, EnvioReparacionResumenDTO> ultimosEnvios(Long servicioId, Collection<Long> neumaticoIds) {
        log.debug("Buscando los últimos envíos al servicio {} de {} neumáticos", servicioId, neumaticoIds.size());
        if (neumaticoIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, EnvioReparacionResumenDTO> ultimos = new HashMap<>();
        // Ordenados de más viejo a más nuevo: al recorrerlos, el último envío de cada neumático pisa al anterior.
        for (EventoEnvioReparacion envio : eventoNeumaticoRepository.findEnviosAServicio(servicioId, neumaticoIds)) {
            ultimos.put(envio.getNeumaticoId(), new EnvioReparacionResumenDTO(envio.getTipoReparacion(), envio.getFecha()));
        }
        log.debug("Últimos envíos al servicio {} encontrados: {} de {}", servicioId, ultimos.size(),
                neumaticoIds.size());
        return ultimos;
    }

}
