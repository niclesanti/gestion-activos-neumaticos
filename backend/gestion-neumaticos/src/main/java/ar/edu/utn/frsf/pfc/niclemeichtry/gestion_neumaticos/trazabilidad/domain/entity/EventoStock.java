package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

/** Ingreso de un neumático al stock de un centro de almacenamiento (HU-39), con el centro de destino. */
@Entity
@DiscriminatorValue("ENVIO_STOCK")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class EventoStock extends EventoNeumatico {
    @Column(name = "centro_almacenamiento_id")
    private Long centroAlmacenamientoId;

    @Column(name = "nombre_centro_almacenamiento", length = 150)
    private String nombreCentroAlmacenamiento;

    @Override
    public TipoEventoNeumatico getTipo() {
        return TipoEventoNeumatico.ENVIO_STOCK;
    }
}
