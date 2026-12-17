package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api;

import java.util.UUID;

/**
 * Ubicación vigente de un neumático. Solo viene completo lo que corresponde a su situación: unidad y
 * posición (montado), centro de almacenamiento (en stock) o servicio de reparación (en reparación). El centro
 * y el servicio traen además su identificador público, porque los nombres pueden repetirse.
 */
public record UbicacionOperativaDTO(
    String unidad,
    String posicion,
    String centroAlmacenamiento,
    UUID centroAlmacenamientoPublicId,
    String servicioReparacion,
    UUID servicioReparacionPublicId
) {

    public static UbicacionOperativaDTO vacia() {
        return new UbicacionOperativaDTO(null, null, null, null, null, null);
    }

    public static UbicacionOperativaDTO deUnidad(String patente, String posicion) {
        return new UbicacionOperativaDTO(patente, posicion, null, null, null, null);
    }

    public static UbicacionOperativaDTO deCentro(UUID publicId, String nombre) {
        return new UbicacionOperativaDTO(null, null, nombre, publicId, null, null);
    }

    public static UbicacionOperativaDTO deServicio(UUID publicId, String nombre) {
        return new UbicacionOperativaDTO(null, null, null, null, nombre, publicId);
    }

}
