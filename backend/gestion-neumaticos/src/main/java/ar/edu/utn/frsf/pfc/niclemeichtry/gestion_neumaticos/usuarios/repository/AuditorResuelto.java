package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.repository;

import java.util.UUID;

/** Fila de {@code usuarios.resolver_auditores}: solo lo que se puede mostrar de quien firmó. */
public interface AuditorResuelto {

    UUID getPublicId();

    String getNombreUsuario();

    String getNombreApellido();
}
