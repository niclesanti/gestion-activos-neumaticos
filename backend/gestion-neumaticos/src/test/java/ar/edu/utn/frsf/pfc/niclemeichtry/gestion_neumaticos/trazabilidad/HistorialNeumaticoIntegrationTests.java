package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.HASH_CLAVE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.autenticacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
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
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditorDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.TipoEventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.service.HistorialNeumaticoService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;

/**
 * Historial de un neumático (HU-33) contra PostgreSQL real, con cada rol de usuario bajo RLS: el orden, la
 * paginación, los datos de cada tipo y el firmante resuelto con la función {@code SECURITY DEFINER}.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class HistorialNeumaticoIntegrationTests {

    private static final OffsetDateTime BASE = OffsetDateTime.parse("2026-11-01T10:00:00Z");

    private final UUID firmante = UUID.randomUUID();
    private final UUID neumatico = UUID.randomUUID();
    private final UUID neumaticoDeBaja = UUID.randomUUID();
    private Long neumaticoId;

    @Autowired
    private HistorialNeumaticoService historialNeumaticoService;

    /** Superusuario del contenedor, no sujeto a RLS: solo para preparar datos. */
    private JdbcTemplate owner;

    @Autowired
    void owner(PostgreSQLContainer postgres) {
        owner = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
    }

    @BeforeEach
    void prepararDatos() {
        owner.update("DELETE FROM trazabilidad.eventos_neumatico");
        owner.update("DELETE FROM neumaticos.neumaticos");
        owner.update("DELETE FROM usuarios.usuarios");
        owner.update("""
                INSERT INTO usuarios.usuarios (public_id, nombre_usuario, nombre_apellido, email, clave, nivel_acceso)
                VALUES (?, 'firmante', 'Fabiana Firmante', 'firmante@neumaticos.local', ?, 'ROLE_EDITOR')""",
                firmante, HASH_CLAVE);
        Long marca = owner.queryForObject("SELECT id FROM neumaticos.marcas_neumaticos WHERE nombre = 'Fate'",
                Long.class);
        String insertar = """
                INSERT INTO neumaticos.neumaticos (public_id, numero_serie, estado_actual, tipo_origen, tipo_actual,
                    situacion_operativa_vigente, marca_id, created_by, updated_by, deleted_at, deleted_by)
                VALUES (?, ?, 'NUEVO', 'TRACCION', 'TRACCION', 'EN_ESPERA', ?, ?, ?, ?, ?)""";
        owner.update(insertar, neumatico, "H-1", marca, firmante, firmante, null, null);
        owner.update(insertar, neumaticoDeBaja, "H-2", marca, firmante, firmante, BASE,
                firmante);
        neumaticoId = owner.queryForObject("SELECT id FROM neumaticos.neumaticos WHERE public_id = ?", Long.class,
                neumatico);
        cargarEventos();
    }

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    private void cargarEventos() {
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, comentario, neumatico_id,
                    proveedor_id, nombre_proveedor)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'COMPRA', ?, ?, 'Compra inicial', ?, 1,
                    'Neumáticos del Litoral S.A.')""", BASE, firmante.toString(), neumaticoId);
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id, unidad_id,
                    patente_unidad, slot_id, posicion_slot, conductor_id, nombre_conductor)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'ASIGNACION', ?, ?, ?, 1, 'AB123CD', 1,
                    'E1-IZQ', 1, 'Juan Pérez')""", BASE.plus(1, ChronoUnit.DAYS), firmante.toString(), neumaticoId);
        // Misma fecha que la asignación: gana el id más alto (se insertó después).
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id, unidad_id,
                    patente_unidad, slot_id, posicion_slot)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'DESASIGNACION', ?, ?, ?, 1, 'AB123CD', 1,
                    'E1-IZQ')""", BASE.plus(1, ChronoUnit.DAYS), firmante.toString(), neumaticoId);
        for (int i = 0; i < 10; i++) {
            owner.update("""
                    INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id, unidad_id,
                        patente_unidad, slot_id, posicion_slot)
                    VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'DESASIGNACION', ?, ?, ?, 1, 'AB123CD',
                        1, 'E1-DER')""", BASE.plus(2 + i, ChronoUnit.DAYS), firmante.toString(), neumaticoId);
        }
        // Evento de otro neumático: no debe aparecer.
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'OTROS', ?, ?, ?)""", BASE,
                firmante.toString(), neumaticoId + 1000);
    }

    private void autenticarComo(NivelAcceso nivel) {
        SecurityContextHolder.getContext().setAuthentication(autenticacion(UUID.randomUUID(), nivel));
    }

    @ParameterizedTest
    @EnumSource(NivelAcceso.class)
    @DisplayName("cada rol lista primero lo más reciente, con el firmante resuelto aunque no lea la tabla de usuarios")
    void listaOrdenadaConFirmante(NivelAcceso nivel) {
        owner.update("""
                INSERT INTO usuarios.usuarios (public_id, nombre_usuario, nombre_apellido, email, clave, nivel_acceso)
                VALUES (?, ?, 'Quien Consulta', ?, ?, ?)""", UUID.randomUUID(), "consulta", "c@neumaticos.local",
                HASH_CLAVE, nivel.name());
        autenticarComo(nivel);

        Page<EventoNeumaticoDTO> pagina = historialNeumaticoService.listarEventos(neumatico, PageRequest.of(0, 20));

        assertThat(pagina.getTotalElements()).isEqualTo(13);
        List<EventoNeumaticoDTO> eventos = pagina.getContent();
        assertThat(eventos).extracting(EventoNeumaticoDTO::fecha).isSortedAccordingTo(
                java.util.Comparator.reverseOrder());
        assertThat(eventos.get(0).posicion()).isEqualTo("E1-DER");
        assertThat(eventos.get(0).registradoPor())
                .isEqualTo(new AuditorDTO(firmante, "firmante", "Fabiana Firmante"));
    }

    @Test
    @DisplayName("misma fecha: desempata por id descendente; cada tipo trae solo sus datos")
    void datosPorTipoYDesempate() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        List<EventoNeumaticoDTO> eventos = historialNeumaticoService
                .listarEventos(neumatico, PageRequest.of(0, 20)).getContent();
        List<EventoNeumaticoDTO> ultimos = eventos.subList(eventos.size() - 3, eventos.size());

        assertThat(ultimos).extracting(EventoNeumaticoDTO::tipo).containsExactly(TipoEventoNeumatico.DESASIGNACION,
                TipoEventoNeumatico.ASIGNACION, TipoEventoNeumatico.COMPRA);
        EventoNeumaticoDTO desasignacion = ultimos.get(0);
        assertThat(desasignacion.unidad()).isEqualTo("AB123CD");
        assertThat(desasignacion.posicion()).isEqualTo("E1-IZQ");
        assertThat(desasignacion.conductor()).isNull();
        EventoNeumaticoDTO asignacion = ultimos.get(1);
        assertThat(asignacion.conductor()).isEqualTo("Juan Pérez");
        assertThat(asignacion.proveedor()).isNull();
        EventoNeumaticoDTO compra = ultimos.get(2);
        assertThat(compra.proveedor()).isEqualTo("Neumáticos del Litoral S.A.");
        assertThat(compra.comentario()).isEqualTo("Compra inicial");
        assertThat(compra.unidad()).isNull();
    }

    @ParameterizedTest
    @EnumSource(NivelAcceso.class)
    @DisplayName("un ingreso a stock guardado sale primero con el nombre del centro, para cada rol")
    void ingresoAStock(NivelAcceso nivel) {
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id,
                    centro_almacenamiento_id, nombre_centro_almacenamiento)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'ENVIO_STOCK', ?, ?, ?, 1,
                    'Depósito Norte')""", BASE.plus(30, ChronoUnit.DAYS), firmante.toString(), neumaticoId);
        autenticarComo(nivel);

        EventoNeumaticoDTO stock = historialNeumaticoService.listarEventos(neumatico, PageRequest.of(0, 1))
                .getContent().get(0);

        assertThat(stock.tipo()).isEqualTo(TipoEventoNeumatico.ENVIO_STOCK);
        assertThat(stock.centroAlmacenamiento()).isEqualTo("Depósito Norte");
        assertThat(stock.unidad()).isNull();
        assertThat(stock.proveedor()).isNull();
    }

    @ParameterizedTest
    @EnumSource(NivelAcceso.class)
    @DisplayName("un envío a reparación guardado sale primero con el servicio, el tipo y el comentario, para cada rol")
    void envioAReparacion(NivelAcceso nivel) {
        owner.update("""
                INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, comentario, neumatico_id,
                    servicio_reparacion_id, nombre_servicio_reparacion, tipo_reparacion)
                VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'ENVIO_REPARACION', ?, ?, 'Hombro', ?, 1,
                    'Gomería Del Centro', 'HOMBROS')""", BASE.plus(31, ChronoUnit.DAYS), firmante.toString(),
                neumaticoId);
        autenticarComo(nivel);

        EventoNeumaticoDTO envio = historialNeumaticoService.listarEventos(neumatico, PageRequest.of(0, 1))
                .getContent().get(0);

        assertThat(envio.tipo()).isEqualTo(TipoEventoNeumatico.ENVIO_REPARACION);
        assertThat(envio.servicioReparacion()).isEqualTo("Gomería Del Centro");
        assertThat(envio.tipoReparacion()).isEqualTo(TipoReparacion.HOMBROS);
        assertThat(envio.comentario()).isEqualTo("Hombro");
        assertThat(envio.centroAlmacenamiento()).isNull();
    }

    @Test
    @DisplayName("pagina sin repetir ni saltear eventos, y sin los de otros neumáticos")
    void paginacion() {
        autenticarComo(NivelAcceso.ROLE_EDITOR);

        Page<EventoNeumaticoDTO> primera = historialNeumaticoService.listarEventos(neumatico, PageRequest.of(0, 10));
        Page<EventoNeumaticoDTO> segunda = historialNeumaticoService.listarEventos(neumatico, PageRequest.of(1, 10));

        assertThat(primera.getContent()).hasSize(10);
        assertThat(primera.isLast()).isFalse();
        assertThat(segunda.getContent()).hasSize(3);
        assertThat(segunda.isLast()).isTrue();
        assertThat(segunda.getContent()).extracting(EventoNeumaticoDTO::tipo)
                .doesNotContain(TipoEventoNeumatico.OTROS);
    }

    @Test
    @DisplayName("el orden que pide el cliente se ignora")
    void ordenDelClienteIgnorado() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        List<EventoNeumaticoDTO> eventos = historialNeumaticoService
                .listarEventos(neumatico, PageRequest.of(0, 5, Sort.by("fecha").ascending())).getContent();

        assertThat(eventos.get(0).fecha()).isAfter(eventos.get(4).fecha());
    }

    @Test
    @DisplayName("un neumático inexistente o con baja lógica no tiene historial: 404")
    void sinHistorial() {
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        assertThatThrownBy(() -> historialNeumaticoService.listarEventos(UUID.randomUUID(), PageRequest.of(0, 10)))
                .isInstanceOf(EntidadNoEncontradaException.class);
        assertThatThrownBy(() -> historialNeumaticoService.listarEventos(neumaticoDeBaja, PageRequest.of(0, 10)))
                .isInstanceOf(EntidadNoEncontradaException.class);
    }

    @Test
    @DisplayName("un firmante que ya no existe trae solo el id")
    void firmanteEliminado() {
        owner.update("DELETE FROM usuarios.usuarios WHERE public_id = ?", firmante);
        owner.update("""
                INSERT INTO usuarios.usuarios (public_id, nombre_usuario, nombre_apellido, email, clave, nivel_acceso)
                VALUES (?, 'consulta', 'Quien Consulta', 'c@neumaticos.local', ?, 'ROLE_LECTOR')""",
                UUID.randomUUID(), HASH_CLAVE);
        autenticarComo(NivelAcceso.ROLE_LECTOR);

        AuditorDTO registradoPor = historialNeumaticoService.listarEventos(neumatico, PageRequest.of(0, 1))
                .getContent().get(0).registradoPor();

        assertThat(registradoPor).isEqualTo(AuditorDTO.desconocido(firmante));
    }
}
