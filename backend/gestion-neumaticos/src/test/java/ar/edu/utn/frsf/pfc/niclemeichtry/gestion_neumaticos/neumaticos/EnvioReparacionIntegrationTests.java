package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.autenticacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.testcontainers.postgresql.PostgreSQLContainer;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestcontainersConfiguration;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.EntidadNoEncontradaException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.exception.NeumaticoNoDisponibleException;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.dto.NeumaticoDetalleDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.domain.entity.SituacionOperativa;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.event.TipoReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.service.NeumaticoService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;

/**
 * Envío de un neumático a un servicio de reparación (HU-36) contra PostgreSQL real, con el rol de base del
 * usuario (gn_editor / gn_lector, bajo RLS): el neumático, el contador del servicio, el stock del centro y el
 * evento de trazabilidad (que escribe el sistema, gn_app, de forma asíncrona) quedan coherentes.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EnvioReparacionIntegrationTests {

	private final UUID editor = UUID.randomUUID();
	private final UUID centro = UUID.randomUUID();
	private final UUID servicioA = UUID.randomUUID();
	private final UUID servicioConBaja = UUID.randomUUID();

	@Autowired
	private NeumaticoService neumaticoService;

	/** Superusuario del contenedor, no sujeto a RLS: solo para preparar y verificar datos. */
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
		owner.update("DELETE FROM almacenamiento.centros_almacenamiento");
		owner.update("DELETE FROM reparacion.servicios_reparacion");
		insertarCentro(centro, "Depósito A", 999301);
		insertarServicio(servicioA, "Gomería A", false);
		insertarServicio(servicioConBaja, "Gomería cerrada", true);
		comoEditor();
	}

	@AfterEach
	void limpiarSesion() {
		SecurityContextHolder.clearContext();
	}

	private void comoEditor() {
		SecurityContextHolder.getContext().setAuthentication(autenticacion(editor, NivelAcceso.ROLE_EDITOR));
	}

	private void insertarCentro(UUID publicId, String nombre, long domicilioId) {
		owner.update("""
				INSERT INTO almacenamiento.centros_almacenamiento
				  (public_id, nombre, cantidad_neumaticos_en_stock, domicilio_id, created_by, updated_by)
				VALUES (?, ?, 0, ?, ?, ?)""", publicId, nombre, domicilioId, editor, editor);
	}

	private void insertarServicio(UUID publicId, String nombre, boolean baja) {
		owner.update("""
				INSERT INTO reparacion.servicios_reparacion
				  (public_id, nombre, cantidad_neumaticos_en_reparacion, created_by, updated_by, deleted_at,
				   deleted_by)
				VALUES (?, ?, 0, ?, ?, CASE WHEN ? THEN now() END, CASE WHEN ? THEN ? END)""",
				publicId, nombre, editor, editor, baja, baja, editor);
	}

	/** Neumático Fate en la situación dada; en stock queda guardado en el centro (y suma a su stock). */
	private UUID insertarNeumatico(String serie, String estado, String situacion, UUID centroDelNeumatico) {
		UUID publicId = UUID.randomUUID();
		owner.update("""
				INSERT INTO neumaticos.neumaticos
				  (public_id, numero_serie, estado_actual, en_espera, kilometraje_total, tipo_origen, tipo_actual,
				   cantidad_recapados, situacion_operativa_vigente, centro_almacenamiento_id, marca_id, created_by,
				   updated_by)
				SELECT ?, ?, ?, ? = 'EN_ESPERA', 1000, 'TRACCION', 'TRACCION', 0, ?,
				       (SELECT id FROM almacenamiento.centros_almacenamiento WHERE public_id = ?),
				       m.id, ?, ?
				FROM neumaticos.marcas_neumaticos m WHERE m.nombre = 'Fate'""",
				publicId, serie, estado, situacion, situacion, centroDelNeumatico, editor, editor);
		if (centroDelNeumatico != null) {
			owner.update("UPDATE almacenamiento.centros_almacenamiento SET cantidad_neumaticos_en_stock = "
					+ "cantidad_neumaticos_en_stock + 1 WHERE public_id = ?", centroDelNeumatico);
		}
		return publicId;
	}

	private Map<String, Object> neumatico(UUID publicId) {
		return owner.queryForMap("""
				SELECT id, estado_actual, cantidad_recapados, situacion_operativa_vigente, en_espera,
				       slot_montado_id, servicio_reparacion_id, centro_almacenamiento_id, updated_by
				FROM neumaticos.neumaticos WHERE public_id = ?""", publicId);
	}

	private Long idServicio(UUID publicId) {
		return owner.queryForObject("SELECT id FROM reparacion.servicios_reparacion WHERE public_id = ?",
				Long.class, publicId);
	}

	private Integer enReparacion(UUID servicio) {
		return owner.queryForObject("""
				SELECT cantidad_neumaticos_en_reparacion FROM reparacion.servicios_reparacion
				WHERE public_id = ?""", Integer.class, servicio);
	}

	private Integer stock(UUID centroConsultado) {
		return owner.queryForObject(
				"SELECT cantidad_neumaticos_en_stock FROM almacenamiento.centros_almacenamiento WHERE public_id = ?",
				Integer.class, centroConsultado);
	}

	private List<Map<String, Object>> eventos(UUID neumaticoPublicId, int esperados) {
		Long neumaticoId = (Long) neumatico(neumaticoPublicId).get("id");
		String consulta = """
				SELECT tipo, usuario, comentario, numero_serie_neumatico, servicio_reparacion_id,
				       nombre_servicio_reparacion, tipo_reparacion
				FROM trazabilidad.eventos_neumatico WHERE neumatico_id = ? ORDER BY fecha""";
		await().atMost(Duration.ofSeconds(10)).untilAsserted(
				() -> assertThat(owner.queryForList(consulta, neumaticoId)).hasSize(esperados));
		return owner.queryForList(consulta, neumaticoId);
	}

	@Test
	@DisplayName("CA5/CA7/CA9: envía un neumático en espera: queda en reparación en el servicio, suma uno a su "
			+ "contador, no toca el estado técnico ni los recapados y registra el evento")
	void enviaDesdeEspera() {
		UUID neumatico = insertarNeumatico("ESP-001", "NUEVO", "EN_ESPERA", null);

		NeumaticoDetalleDTO ficha = neumaticoService.enviarAReparacion(neumatico, servicioA,
				TipoReparacion.RECAPADO, "  Hombro izquierdo ", editor.toString());

		assertThat(ficha.situacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_REPARACION);
		assertThat(ficha.ubicacion().servicioReparacion()).isEqualTo("Gomería A");
		assertThat(ficha.ubicacion().centroAlmacenamiento()).isNull();
		Map<String, Object> guardado = neumatico(neumatico);
		assertThat(guardado.get("situacion_operativa_vigente")).isEqualTo("EN_REPARACION");
		assertThat(guardado.get("en_espera")).isEqualTo(false);
		assertThat(guardado.get("servicio_reparacion_id")).isEqualTo(idServicio(servicioA));
		assertThat(guardado.get("centro_almacenamiento_id")).isNull();
		assertThat(guardado.get("slot_montado_id")).isNull();
		assertThat(guardado.get("estado_actual")).isEqualTo("NUEVO");
		assertThat(guardado.get("cantidad_recapados")).isEqualTo(0);
		assertThat(guardado.get("updated_by")).isEqualTo(editor);
		assertThat(enReparacion(servicioA)).isOne();
		assertThat(owner.queryForObject("SELECT updated_by FROM reparacion.servicios_reparacion "
				+ "WHERE public_id = ?", UUID.class, servicioA)).isEqualTo(editor);
		assertThat(eventos(neumatico, 1)).containsExactly(Map.of(
				"tipo", "ENVIO_REPARACION",
				"usuario", editor.toString(),
				"comentario", "Hombro izquierdo",
				"numero_serie_neumatico", "ESP-001",
				"servicio_reparacion_id", idServicio(servicioA),
				"nombre_servicio_reparacion", "Gomería A",
				"tipo_reparacion", "RECAPADO"));
	}

	@Test
	@DisplayName("CA6: envía un neumático en stock: el centro de origen resta uno y el servicio suma uno")
	void enviaDesdeStock() {
		UUID neumatico = insertarNeumatico("STK-001", "NUEVO_USADO", "EN_STOCK", centro);

		neumaticoService.enviarAReparacion(neumatico, servicioA, TipoReparacion.HOMBROS, null, editor.toString());

		assertThat(stock(centro)).isZero();
		assertThat(enReparacion(servicioA)).isOne();
		assertThat(owner.queryForObject("SELECT updated_by FROM almacenamiento.centros_almacenamiento "
				+ "WHERE public_id = ?", UUID.class, centro)).isEqualTo(editor);
		Map<String, Object> guardado = neumatico(neumatico);
		assertThat(guardado.get("situacion_operativa_vigente")).isEqualTo("EN_REPARACION");
		assertThat(guardado.get("centro_almacenamiento_id")).isNull();
		assertThat(eventos(neumatico, 1)).singleElement().satisfies(evento -> {
			assertThat(evento.get("tipo_reparacion")).isEqualTo("HOMBROS");
			assertThat(evento.get("comentario")).isNull();
		});
	}

	@Test
	@DisplayName("CA10/CA11: montado, en reparación o de baja: 409 sin cambios de situación, de stock, del "
			+ "contador del servicio ni evento")
	void rechazados() {
		UUID montado = insertarNeumatico("MON-001", "NUEVO_USADO", "MONTADO", null);
		List<UUID> noDisponibles = List.of(
				montado,
				insertarNeumatico("REP-001", "NUEVO_USADO", "EN_REPARACION", null),
				insertarNeumatico("BAJ-001", "DE_BAJA", "EN_ESPERA", null),
				insertarNeumatico("BAJ-002", "NUEVO_USADO", "DE_BAJA", null));

		for (UUID noDisponible : noDisponibles) {
			assertThatThrownBy(() -> neumaticoService.enviarAReparacion(noDisponible, servicioA,
					TipoReparacion.OTROS, null, editor.toString()))
					.isInstanceOf(NeumaticoNoDisponibleException.class);
		}

		assertThat(enReparacion(servicioA)).isZero();
		assertThat(neumatico(montado).get("situacion_operativa_vigente")).isEqualTo("MONTADO");
		assertThat(owner.queryForObject("SELECT count(*) FROM trazabilidad.eventos_neumatico", Integer.class))
				.isZero();
	}

	@Test
	@DisplayName("neumático inexistente o con baja lógica, servicio inexistente o dado de baja: 404 sin cambios")
	void noEncontrados() {
		UUID enStock = insertarNeumatico("STK-002", "NUEVO", "EN_STOCK", centro);
		UUID conBaja = insertarNeumatico("ESP-002", "NUEVO", "EN_ESPERA", null);
		owner.update("UPDATE neumaticos.neumaticos SET deleted_at = now(), deleted_by = ? WHERE public_id = ?",
				editor, conBaja);

		assertThatThrownBy(() -> neumaticoService.enviarAReparacion(UUID.randomUUID(), servicioA,
				TipoReparacion.OTROS, null, editor.toString())).isInstanceOf(EntidadNoEncontradaException.class);
		assertThatThrownBy(() -> neumaticoService.enviarAReparacion(conBaja, servicioA, TipoReparacion.OTROS, null,
				editor.toString())).isInstanceOf(EntidadNoEncontradaException.class);
		assertThatThrownBy(() -> neumaticoService.enviarAReparacion(enStock, UUID.randomUUID(),
				TipoReparacion.OTROS, null, editor.toString())).isInstanceOf(EntidadNoEncontradaException.class);
		assertThatThrownBy(() -> neumaticoService.enviarAReparacion(enStock, servicioConBaja,
				TipoReparacion.OTROS, null, editor.toString())).isInstanceOf(EntidadNoEncontradaException.class);

		assertThat(neumatico(enStock).get("situacion_operativa_vigente")).isEqualTo("EN_STOCK");
		assertThat(stock(centro)).isOne();
		assertThat(enReparacion(servicioConBaja)).isZero();
		assertThat(owner.queryForObject("SELECT count(*) FROM trazabilidad.eventos_neumatico", Integer.class))
				.isZero();
	}

	@Test
	@DisplayName("CA12: con el rol de base del lector no se puede enviar: nada cambia")
	void lectorNoEnvia() {
		UUID neumatico = insertarNeumatico("ESP-003", "NUEVO", "EN_ESPERA", null);
		SecurityContextHolder.getContext().setAuthentication(autenticacion(UUID.randomUUID(), NivelAcceso.ROLE_LECTOR));

		assertThatThrownBy(() -> neumaticoService.enviarAReparacion(neumatico, servicioA, TipoReparacion.OTROS,
				null, editor.toString())).isInstanceOf(DataAccessException.class);

		assertThat(neumatico(neumatico).get("situacion_operativa_vigente")).isEqualTo("EN_ESPERA");
		assertThat(enReparacion(servicioA)).isZero();
	}

	@Test
	@DisplayName("dos neumáticos enviados a la vez al mismo servicio: el contador suma dos, sin perder un incremento")
	void enviosSimultaneos() throws Exception {
		UUID primero = insertarNeumatico("ESP-004", "NUEVO", "EN_ESPERA", null);
		UUID segundo = insertarNeumatico("ESP-005", "NUEVO", "EN_ESPERA", null);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			CountDownLatch salida = new CountDownLatch(1);
			Future<NeumaticoDetalleDTO> a = pool.submit(envio(primero, salida));
			Future<NeumaticoDetalleDTO> b = pool.submit(envio(segundo, salida));
			salida.countDown();
			a.get(30, TimeUnit.SECONDS);
			b.get(30, TimeUnit.SECONDS);
		} finally {
			pool.shutdownNow();
		}

		assertThat(enReparacion(servicioA)).isEqualTo(2);
	}

	private Callable<NeumaticoDetalleDTO> envio(UUID neumatico, CountDownLatch salida) {
		return () -> {
			SecurityContextHolder.getContext().setAuthentication(autenticacion(editor, NivelAcceso.ROLE_EDITOR));
			try {
				salida.await();
				return neumaticoService.enviarAReparacion(neumatico, servicioA, TipoReparacion.VULCANIZADO, null,
						editor.toString());
			} finally {
				SecurityContextHolder.clearContext();
			}
		};
	}

	@Test
	@DisplayName("la base exige servicio y tipo en los eventos de envío, solo en ellos y con un tipo de la lista")
	void restriccionDelEvento() {
		String insert = """
				INSERT INTO trazabilidad.eventos_neumatico
				  (id, tipo, fecha, usuario, neumatico_id, servicio_reparacion_id, nombre_servicio_reparacion,
				   tipo_reparacion)
				VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), ?, now(), 'u', 1, ?, ?, ?)""";

		assertThatThrownBy(() -> owner.update(insert, "ENVIO_REPARACION", null, null, null))
				.isInstanceOf(DataAccessException.class);
		assertThatThrownBy(() -> owner.update(insert, "ENVIO_REPARACION", 1L, "Gomería", null))
				.isInstanceOf(DataAccessException.class);
		assertThatThrownBy(() -> owner.update(insert, "ENVIO_REPARACION", 1L, "Gomería", "NINGUNO"))
				.isInstanceOf(DataAccessException.class);
		assertThatThrownBy(() -> owner.update(insert, "COMPRA", 1L, "Gomería", "OTROS"))
				.isInstanceOf(DataAccessException.class);
		assertThat(owner.update(insert, "ENVIO_REPARACION", 1L, "Gomería", "OTROS")).isOne();
		assertThat(owner.update(insert, "OTROS", null, null, null)).isOne();
	}

}
