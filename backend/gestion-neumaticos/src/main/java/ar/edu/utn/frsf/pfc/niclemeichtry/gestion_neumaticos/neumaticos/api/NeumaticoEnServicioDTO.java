package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.api;

import java.util.UUID;

/**
 * Neumático que está en reparación en un servicio, para auditarlo desde otros módulos.
 *
 * @param id           id interno (para cruzar con el historial; no sale del backend).
 * @param publicId     identificador público.
 * @param numeroSerie  número de serie (puede faltar).
 * @param marca        nombre de la marca.
 * @param estadoActual estado técnico, como texto: el enum es interno del módulo.
 */
public record NeumaticoEnServicioDTO(
    Long id,
    UUID publicId,
    String numeroSerie,
    String marca,
    String estadoActual
) {

}
