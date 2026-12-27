package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.entity.ServicioReparacion;
import jakarta.persistence.LockModeType;

public interface ServicioReparacionRepository extends JpaRepository<ServicioReparacion, Long>, JpaSpecificationExecutor<ServicioReparacion> {

    boolean existsByNombreIgnoreCase(String nombre);

    List<ServicioReparacion> findAllByDeletedAtIsNullOrderByNombreAsc();

    Page<ServicioReparacion> findByDeletedAtIsNull(Pageable pageable);

    Optional<ServicioReparacion> findByPublicIdAndDeletedAtIsNull(UUID publicId);

    /** Servicio sin baja lógica bloqueado hasta el fin de la transacción: dos envíos concurrentes no pierden un incremento. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ServicioReparacion s WHERE s.publicId = :publicId AND s.deletedAt IS NULL")
    Optional<ServicioReparacion> findActivoParaActualizarByPublicId(UUID publicId);

}
