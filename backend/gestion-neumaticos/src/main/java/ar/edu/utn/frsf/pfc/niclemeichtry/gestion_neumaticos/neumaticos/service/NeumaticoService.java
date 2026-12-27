package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.FiltroAuditoria;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.RegistroAuditoriaDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.MarcaNeumaticoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoDetalleDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoListadoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoRequestDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoResponseDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.EstadoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.SituacionOperativa;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;

public interface NeumaticoService {

    /**
     * Registra un neumático (HU-11). Queda {@code EN_ESPERA} de que se opere con
     * él, con su tipo de eje actual tal como lo indicó el usuario. El número de
     * serie se guarda en mayúsculas y sin espacios en los extremos (vacío = sin
     * número de serie). Si el estado es {@code NUEVO}, publica el evento de
     * compra {@code NeumaticoComprado}, que trazabilidad registra de forma
     * asíncrona.
     *
     * @param neumaticoRequestDTO datos del alta, ya validados con Bean Validation.
     * @param usuario             identificador público del usuario que hace el alta.
     * @return el neumático registrado.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadDuplicadaException
     *         si ya existe un neumático con el mismo número de serie.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si la marca, o el proveedor de un neumático nuevo, no existen.
     */
    NeumaticoResponseDTO registrarNeumatico(NeumaticoRequestDTO neumaticoRequestDTO, String usuario);

    /**
     * Busca neumáticos activos (HU-28), paginados. Los filtros son opcionales y se combinan con AND: el
     * número de serie coincide por contenido y sin distinguir mayúsculas; marca y estado por igualdad; las
     * situaciones operativas, cualquiera de las indicadas (HU-31); el centro, por su identificador público
     * (uno inexistente devuelve una página vacía). Cada fila trae el nombre del centro si está en stock.
     * Solo se ordena por número de serie.
     *
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException si se ordena por otro campo.
     */
    Page<NeumaticoListadoDTO> buscar(String numeroSerie, Long marcaId, EstadoNeumatico estado,
            Collection<SituacionOperativa> situaciones, UUID centro, Pageable pageable);

    /**
     * Ficha de un neumático (HU-14): datos técnicos, situación vigente y ubicación (unidad y posición,
     * centro o servicio, según la situación; en espera o de baja no tiene). Un neumático de baja
     * operativa se devuelve; uno con baja lógica se comporta como inexistente.
     *
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si no existe o tiene baja lógica.
     */
    NeumaticoDetalleDTO obtenerDetalle(UUID publicId);

    /**
     * Ingresa un neumático al stock de un centro de almacenamiento (HU-39). Sirve para el que está en espera
     * (recién comprado o desmontado) y para trasladar uno que ya está en stock de otro centro: suma uno al
     * destino, resta uno al origen si lo hay, lo deja {@code EN_STOCK} en el destino y publica el evento
     * {@code NeumaticoIngresadoAStock}, que trazabilidad registra de forma asíncrona.
     *
     * @param publicId       identificador público del neumático.
     * @param centroPublicId identificador público del centro de destino.
     * @param usuario        identificador público del usuario que registra el ingreso.
     * @return la ficha actualizada del neumático.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si el neumático no existe o tiene baja lógica, o el centro no existe o está dado de baja.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.NeumaticoNoDisponibleException
     *         si está montado, en reparación o de baja, o ya está en ese mismo centro.
     */
    NeumaticoDetalleDTO ingresarACentro(UUID publicId, UUID centroPublicId, String usuario);

    /**
     * Envía un neumático a un servicio de reparación (HU-36). Sirve para el que está en espera o en stock:
     * si estaba en stock, el centro lo descuenta; el servicio suma uno a sus neumáticos en reparación; el
     * neumático queda {@code EN_REPARACION} en ese servicio, sin tocar su estado técnico ni sus recapados,
     * y se publica el evento {@code NeumaticoEnviadoAReparacion}, que trazabilidad registra de forma asíncrona.
     *
     * @param publicId         identificador público del neumático.
     * @param servicioPublicId identificador público del servicio de destino.
     * @param tipo             tipo de reparación solicitada.
     * @param comentario       observación opcional del envío (vacío equivale a no tenerla).
     * @param usuario          identificador público del usuario que registra el envío.
     * @return la ficha actualizada del neumático.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException
     *         si el neumático no existe o tiene baja lógica, o el servicio no existe o está dado de baja.
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.NeumaticoNoDisponibleException
     *         si está montado (hay que desmontarlo primero), ya en reparación o de baja.
     */
    NeumaticoDetalleDTO enviarAReparacion(UUID publicId, UUID servicioPublicId, TipoReparacion tipo,
            String comentario, String usuario);

    /** Marcas de neumáticos disponibles, ordenadas por nombre. */
    List<MarcaNeumaticoResponseDTO> listarMarcas();

    /**
     * Fichas de auditoría (alta, última modificación y baja) de neumáticos, paginadas y
     * filtradas. Solo para administradores; el orden se limita a los campos de auditoría.
     *
     * @throws ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException si se ordena por otro campo.
     */
    Page<RegistroAuditoriaDTO> listarAuditoria(FiltroAuditoria filtro, Pageable pageable);

}
