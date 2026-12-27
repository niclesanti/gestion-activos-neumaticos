package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.NeumaticoEnReparacionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionOpcionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.ServicioReparacionResponseDTO;

public interface ServicioReparacionService {

    /** Da de alta un servicio de reparación (HU-18); {@code usuario} es el publicId de quien lo registra. */
    ServicioReparacionResponseDTO registrarServicioReparacion(ServicioReparacionRequestDTO request, String usuario);

    /**
     * Servicios activos con su cantidad de neumáticos en reparación, ordenados por nombre y sin paginar.
     * Los dados de baja no figuran. El selector del envío a reparación (HU-36) usa la versión paginada.
     */
    List<ServicioReparacionListadoDTO> listarServicios();

    /**
     * Página de servicios activos con su carga y domicilio. El orden es fijo (nombre y, entre homónimos, id)
     * para que las páginas no repitan ni salteen servicios; el que traiga {@code pageable} se ignora.
     */
    Page<ServicioReparacionOpcionDTO> listarServiciosPaginados(Pageable pageable);

    /**
     * Fichas de auditoría (alta, última modificación y baja) de servicios de reparación, paginadas y
     * filtradas. Solo para administradores; el orden se limita a los campos de auditoría.
     *
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException si se ordena por otro campo.
     */
    Page<RegistroAuditoriaDTO> listarAuditoria(FiltroAuditoria filtro, Pageable pageable);

    /**
     * Neumáticos que están en reparación en el servicio (HU-37), con su último envío, paginados. Se ordena por
     * {@code numeroSerie} (por defecto) o {@code fechaEnvio}, con desempate fijo; sin envío registrado va al final.
     *
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException si el servicio no existe o está dado de baja.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException si se ordena por otro campo.
     */
    Page<NeumaticoEnReparacionDTO> listarNeumaticosEnReparacion(UUID publicId, Pageable pageable);

}
