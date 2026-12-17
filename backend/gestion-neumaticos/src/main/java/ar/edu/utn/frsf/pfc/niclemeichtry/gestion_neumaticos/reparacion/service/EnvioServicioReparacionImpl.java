package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.EnvioServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api.ServicioReparacionDestinoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.repository.ServicioReparacionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Contador de neumáticos en reparación de los servicios, para el módulo de neumáticos (puerto de su API). */
@Service
@Slf4j
@RequiredArgsConstructor
public class EnvioServicioReparacionImpl implements EnvioServicioReparacion {

    private final ServicioReparacionRepository servicioRepository;

    @Override
    @Transactional
    public ServicioReparacionDestinoDTO registrarEnvio(UUID servicioPublicId) {
        log.debug("Registrando un envío al servicio de reparación {}", servicioPublicId);
        ServicioReparacion servicio = servicioRepository.findActivoParaActualizarByPublicId(servicioPublicId)
                .orElseThrow(() -> {
                    log.warn("Envío rechazado: el servicio de reparación {} no existe o está dado de baja",
                            servicioPublicId);
                    return new EntidadNoEncontradaException("El servicio de reparación indicado no existe");
                });
        servicio.enviarNeumaticoReparacion();
        log.info("Servicio de reparación {} con un neumático más en reparación (hay {})", servicioPublicId,
                servicio.getCantidadNeumaticosEnReparacion());
        return new ServicioReparacionDestinoDTO(servicio.getId(), servicio.getNombre());
    }

}
