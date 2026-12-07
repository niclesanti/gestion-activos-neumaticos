package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api;

/**
 * Centro de almacenamiento al que ingresó un neumático.
 *
 * @param id     id interno del centro.
 * @param nombre nombre del centro en ese momento.
 */
public record CentroStockDTO(Long id, String nombre) {

}
