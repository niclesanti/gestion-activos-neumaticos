package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

/** Envío de un neumático a un servicio de reparación (HU-36), con el servicio de destino y el tipo pedido. */
@Entity
@DiscriminatorValue("ENVIO_REPARACION")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class EventoEnvioReparacion extends EventoNeumatico {
    @Column(name = "servicio_reparacion_id")
    private Long servicioReparacionId;

    @Column(name = "nombre_servicio_reparacion", length = 150)
    private String nombreServicioReparacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_reparacion", length = 20)
    private TipoReparacion tipoReparacion;

    @Override
    public TipoEventoNeumatico getTipo() {
        return TipoEventoNeumatico.ENVIO_REPARACION;
    }
}
