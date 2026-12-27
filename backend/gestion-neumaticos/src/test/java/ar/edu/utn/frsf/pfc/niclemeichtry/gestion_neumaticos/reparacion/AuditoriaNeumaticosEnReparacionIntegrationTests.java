package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.autenticacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.testcontainers.postgresql.PostgreSQLContainer;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestcontainersConfiguration;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.ParametroInvalidoException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.domain.dto.NeumaticoEnReparacionDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.reparacion.service.ServicioReparacionService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;

/**
 * Auditoría de los neumáticos en reparación de un servicio (HU-37) contra PostgreSQL real, con cada rol bajo
 * RLS: qué neumáticos entran, el último envío de cada uno, el orden por serie y por fecha y la paginación.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AuditoriaNeumaticosEnReparacionIntegrationTests {

    private static final OffsetDateTime BASE = OffsetDateTime.parse("2026-12-01T10:00:00Z");

    private final UUID firmante = UUID.randomUUID();
    private final UUID servicio = UUID.randomUUID();
    private final UUID servicioDeBaja = UUID.randomUUID();
    private Long servicioId;
    private Long otroServicioId;
    private Long servicioDeBajaId;

    @Autowired
    private ServicioReparacionService servicioReparacionService;

    /** Superusuario del contenedor, no sujeto a RLS: solo para preparar datos. */
    private JdbcTemplate owner;

    @Autowired
    void owner(PostgreSQLContainer postgres) {
        owner = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
    }

    @BeforeEach
    void prepararDatos() {
        servicioId = insertarServicio(servicio, "Gomería Auditada " + servicio, null);
        otroServicioId = insertarServicio(UUID.randomUUID(), "Otra Gomería " + UUID.randomUUID(), null);
        servicioDeBajaId = insertarServicio(servicioDeBaja, "Gomería Cerrada " + servicioDeBaja, BASE);

        Long a = neumatico("AUD-A", "EN_REPARACION", servicioId, null);
        Long b = neumatico("AUD-B", "EN_REPARACION", servicioId, null);
        neumatico("AUD-C", "EN_REPARACION", servicioId, null);
        // Quedaron con la referencia al servicio, pero ya no están en reparación o fueron dados de baja.
        neumatico("AUD-STOCK", "EN_STOCK", servicioId, null);
        neumatico("AUD-BAJA", "EN_REPARACION", servicioId, BASE);
        // En reparación en otro servicio.
        Long d = neumatico("AUD-OTRO", "EN_REPARACION", otroServicioId, null);

        // A se envió dos veces a este servicio: vale el último. B tiene además un envío a otro servicio.
        envio(a, servicioId, TipoReparacion.OTROS, BASE.plusDays(1));
        envio(a, servicioId, TipoReparacion.HOMBROS, BASE.plusDays(5));
        envio(b, servicioId, TipoReparacion.RECAPADO, BASE.plusDays(3));
        envio(b, otroServicioId, TipoReparacion.VULCANIZADO, BASE.plusDays(9));
        envio(d, otroServicioId, TipoReparacion.OTROS, BASE.plusDays(2));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        List<Long> servicios = List.of(servicioId, otroServicioId, servicioDeBajaId);
        for (Long id : servicios) {
            owner.update("DELETE FROM trazabilidad.eventos_neumatico WHERE servicio_reparacion_id = ?", id);
            owner.update("DELETE FROM neumaticos.neumaticos WHERE servicio_reparacion_id = ?", id);
            owner.update("DELETE FROM reparacion.servicios_reparacion WHERE id = ?", id);
        }
    }

    private Long insertarServicio(UUID publicId, String nombre, OffsetDateTime baja) {
        owner.update("""
                INSERT INTO reparacion.servicios_reparacion (public_id, nombre, deleted_at, deleted_by)
                VALUES (?, ?, ?, ?)""", publicId, nombre, baja, baja == null ? null : firmante);
        return owner.queryForObject("SELECT id FROM reparacion.servicios_reparacion WHERE public_id = ?",
                Long.class, publicId);
    }

    private Long neumatico(String serie, String situacion, Long servicioId, OffsetDateTime baja) {
        Long marca = owner.queryForObject("SELECT id FROM neumaticos.marcas_neumaticos WHERE nombre = 'Fate'",
                Long.class);
        String numeroSerie = serie + "-" + servicio.toString().substring(0, 8).toUpperCase();
        owner.update("""
                INSERT INTO neumaticos.neumaticos (public_id, numero_serie, estado_actual, tipo_origen, tipo_actual,
                    situacion_operativa_vigente, servicio_reparacion_id, marca_id, created_by, updated_by,
                    deleted_at, deleted_by)
                VALUES (?, ?, 'NUEVO_USADO', 'TRACCION', 'TRACCION', ?, ?, ?, ?, ?, ?, ?)""",
                UUID.randomUUID(), numeroSerie, situacion, servicioId, marca, firmante, firmante, baja,
                baja == null ? null : firmante);
        return owner.queryForObject("SELECT id FROM neumaticos.neumaticos WHERE numero_serie = ?", Long.class,
                numeroSerie);
    }

    private void envio(Long neumaticoId, Long servicioId, TipoReparacion tipo, OffsetDateTime fecha) {
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id,
                    servicio_reparacion_id, nombre_servicio_reparacion, tipo_reparacion)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'ENVIO_REPARACION', ?, ?, ?, ?,
                    'Gomería', ?)""", fecha, firmante.toString(), neumaticoId, servicioId, tipo.name());
    }

    private void autenticarComo(NivelAcceso nivel) {
        SecurityContextHolder.getContext().setAuthentication(autenticacion(UUID.randomUUID(), nivel));
    }

    private static List<String> prefijos(Page<NeumaticoEnReparacionDTO> pagina) {
        return pagina.getContent().stream().map(fila -> fila.numeroSerie().substring(0, 5)).toList();
    }

    @ParameterizedTest
    @EnumSource(NivelAcceso.class)
    @DisplayName("cada rol ve solo los neumáticos en reparación del servicio, por serie, con su último envío")
    void listaPorSerie(NivelAcceso nivel) {
        autenticarComo(nivel);

        Page<NeumaticoEnReparacionDTO> pagina = servicioReparacionService.listarNeumaticosEnReparacion(servicio,
                PageRequest.of(0, 10));

        assertThat(prefijos(pagina)).containsExactly("AUD-A", "AUD-B", "AUD-C");
        assertThat(pagina.getTotalElements()).isEqualTo(3);
        NeumaticoEnReparacionDTO a = pagina.getContent().get(0);
        assertThat(a.marca()).isEqualTo("Fate");
        assertThat(a.estadoActual()).isEqualTo("NUEVO_USADO");
        assertThat(a.tipoReparacion()).isEqualTo(TipoReparacion.HOMBROS);
        assertThat(a.fechaEnvio()).isEqualTo(BASE.plusDays(5).toInstant());
        assertThat(pagina.getContent().get(1).tipoReparacion()).isEqualTo(TipoReparacion.RECAPADO);
        // Sin evento registrado: se lista igual, con tipo y fecha vacíos.
        assertThat(pagina.getContent().get(2).tipoReparacion()).isNull();
        assertThat(pagina.getContent().get(2).fechaEnvio()).isNull();
    }

    @Test
    @DisplayName("ordena por serie descendente y pagina con total y páginas exactos")
    void paginaPorSerie() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        Page<NeumaticoEnReparacionDTO> primera = servicioReparacionService.listarNeumaticosEnReparacion(servicio,
                PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "numeroSerie")));
        Page<NeumaticoEnReparacionDTO> segunda = servicioReparacionService.listarNeumaticosEnReparacion(servicio,
                PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "numeroSerie")));

        assertThat(prefijos(primera)).containsExactly("AUD-C", "AUD-B");
        assertThat(prefijos(segunda)).containsExactly("AUD-A");
        assertThat(primera.getTotalElements()).isEqualTo(3);
        assertThat(primera.getTotalPages()).isEqualTo(2);
    }

    @Test
    @DisplayName("ordena por fecha de envío: ascendente y descendente, con los sin evento siempre al final")
    void ordenaPorFecha() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        Page<NeumaticoEnReparacionDTO> ascendente = servicioReparacionService.listarNeumaticosEnReparacion(
                servicio, PageRequest.of(0, 10, Sort.by("fechaEnvio")));
        Page<NeumaticoEnReparacionDTO> descendente = servicioReparacionService.listarNeumaticosEnReparacion(
                servicio, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaEnvio")));
        Page<NeumaticoEnReparacionDTO> segundaPagina = servicioReparacionService.listarNeumaticosEnReparacion(
                servicio, PageRequest.of(1, 2, Sort.by("fechaEnvio")));

        assertThat(prefijos(ascendente)).containsExactly("AUD-B", "AUD-A", "AUD-C");
        assertThat(prefijos(descendente)).containsExactly("AUD-A", "AUD-B", "AUD-C");
        assertThat(prefijos(segundaPagina)).containsExactly("AUD-C");
        assertThat(segundaPagina.getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("un servicio sin neumáticos en reparación devuelve total 0")
    void servicioSinNeumaticos() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);
        UUID vacio = UUID.randomUUID();
        Long vacioId = insertarServicio(vacio, "Gomería Vacía " + vacio, null);
        try {
            Page<NeumaticoEnReparacionDTO> pagina = servicioReparacionService.listarNeumaticosEnReparacion(vacio,
                    PageRequest.of(0, 10));

            assertThat(pagina.getContent()).isEmpty();
            assertThat(pagina.getTotalElements()).isZero();
        } finally {
            owner.update("DELETE FROM reparacion.servicios_reparacion WHERE id = ?", vacioId);
        }
    }

    @Test
    @DisplayName("un servicio inexistente o con baja lógica responde 404")
    void servicioInexistenteODeBaja() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        assertThatThrownBy(() -> servicioReparacionService.listarNeumaticosEnReparacion(UUID.randomUUID(),
                PageRequest.of(0, 10))).isInstanceOf(EntidadNoEncontradaException.class);
        assertThatThrownBy(() -> servicioReparacionService.listarNeumaticosEnReparacion(servicioDeBaja,
                PageRequest.of(0, 10))).isInstanceOf(EntidadNoEncontradaException.class);
    }

    @Test
    @DisplayName("ordenar por un campo fuera de la lista blanca responde 400")
    void ordenInvalido() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        assertThatThrownBy(() -> servicioReparacionService.listarNeumaticosEnReparacion(servicio,
                PageRequest.of(0, 10, Sort.by("marca")))).isInstanceOf(ParametroInvalidoException.class);
    }
}
