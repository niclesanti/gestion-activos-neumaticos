package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain;

import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException;

/** Lista blanca de campos por los que se puede ordenar los neumáticos en reparación de un servicio. */
public final class OrdenNeumaticosEnReparacion {

    public static final String NUMERO_SERIE = "numeroSerie";
    public static final String FECHA_ENVIO = "fechaEnvio";

    private static final Set<String> CAMPOS_PERMITIDOS = Set.of(NUMERO_SERIE, FECHA_ENVIO);

    private OrdenNeumaticosEnReparacion() {
    }

    /**
     * Criterio de orden pedido: el primero de {@code sort}, o número de serie ascendente si no se pidió.
     *
     * @throws ParametroInvalidoException si algún criterio es de otro campo.
     */
    public static Sort.Order de(Pageable pageable) {
        for (Sort.Order orden : pageable.getSort()) {
            if (!CAMPOS_PERMITIDOS.contains(orden.getProperty())) {
                throw new ParametroInvalidoException("Solo se puede ordenar por número de serie o fecha de envío");
            }
        }
        return pageable.getSort().stream().findFirst().orElse(Sort.Order.asc(NUMERO_SERIE));
    }
}
