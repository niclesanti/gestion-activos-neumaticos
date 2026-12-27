package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditorDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.mapper.UsuarioMapper;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.mapper.UsuarioMapperImpl;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.repository.AuditorResuelto;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AuditoresResolverImplTest {

    @Mock private UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper = new UsuarioMapperImpl();

    private static AuditorResuelto resuelto(UUID publicId, String nombreUsuario, String nombreApellido) {
        AuditorResuelto fila = mock(AuditorResuelto.class);
        when(fila.getPublicId()).thenReturn(publicId);
        when(fila.getNombreUsuario()).thenReturn(nombreUsuario);
        when(fila.getNombreApellido()).thenReturn(nombreApellido);
        return fila;
    }

    @Test
    @DisplayName("resuelve los usuarios pedidos en una sola consulta, indexados por publicId")
    void resuelveEnUnaConsulta() {
        UUID admin = UUID.randomUUID();
        UUID editor = UUID.randomUUID();
        Set<UUID> ids = Set.of(admin, editor, UUID.randomUUID());
        AuditorResuelto filaAdmin = resuelto(admin, "victoria.administrador", "Victoria Admin");
        AuditorResuelto filaEditor = resuelto(editor, "santiago.editor", "Santiago Editor");
        when(usuarioRepository.resolverAuditores(any(UUID[].class))).thenReturn(List.of(filaAdmin, filaEditor));

        var resultado = new AuditoresResolverImpl(usuarioRepository, usuarioMapper).resolver(ids);

        assertThat(resultado).containsOnlyKeys(admin, editor);
        assertThat(resultado.get(admin)).isEqualTo(new AuditorDTO(admin, "victoria.administrador", "Victoria Admin"));
        ArgumentCaptor<UUID[]> pedidos = ArgumentCaptor.forClass(UUID[].class);
        org.mockito.Mockito.verify(usuarioRepository).resolverAuditores(pedidos.capture());
        assertThat(pedidos.getValue()).containsExactlyInAnyOrderElementsOf(ids);
    }

    @Test
    @DisplayName("sin ids no consulta la base")
    void sinIds() {
        assertThat(new AuditoresResolverImpl(usuarioRepository, usuarioMapper).resolver(Set.of())).isEmpty();

        verifyNoInteractions(usuarioRepository);
    }
}
