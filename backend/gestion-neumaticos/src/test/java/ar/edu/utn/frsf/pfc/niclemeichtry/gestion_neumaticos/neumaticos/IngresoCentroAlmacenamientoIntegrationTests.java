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
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.neumaticos.service.NeumaticoService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;

/**
 * Ingreso de un neumático a un centro de almacenamiento (HU-39) contra PostgreSQL real, con el rol de base del
 * usuario (gn_editor / gn_lector, bajo RLS): el neumático, el stock de los centros y el evento de trazabilidad
 * (que escribe el sistema, gn_app, de forma asíncrona) quedan coherentes.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IngresoCentroAlmacenamientoIntegrationTests {

	private final UUID editor = UUID.randomUUID();
	private final UUID centroA = UUID.randomUUID();
	private final UUID centroB = UUID.randomUUID();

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
		insertarCentro(centroA, "Depósito A", 0, 999201, false);
		insertarCentro(centroB, "Depósito B", 0, 999202, false);
		comoEditor();
	}

	@AfterEach
	void limpiarSesion() {
		SecurityContextHolder.clearContext();
	}

	private void comoEditor() {
		SecurityContextHolder.getContext().setAuthentication(autenticacion(editor, NivelAcceso.ROLE_EDITOR));
	}

	private void insertarCentro(UUID publicId, String nombre, int stock, long domicilioId, boolean baja) {
		owner.update("""
				INSERT INTO almacenamiento.centros_almacenamiento
				  (public_id, nombre, cantidad_neumaticos_en_stock, domicilio_id, created_by, updated_by,
				   deleted_at, deleted_by)
				VALUES (?, ?, ?, ?, ?, ?, CASE WHEN ? THEN now() END, CASE WHEN ? THEN ? END)""",
				publicId, nombre, stock, domicilioId, editor, editor, baja, baja, editor);
	}

	/** Neumático Fate en la situación dada; en stock queda guardado en el centro indicado (y suma a su stock). */
	private UUID insertarNeumatico(String serie, String estado, String situacion, UUID centro) {
		UUID publicId = UUID.randomUUID();
		owner.update("""
				INSERT INTO neumaticos.neumaticos
				  (public_id, numero_serie, estado_actual, en_espera, kilometraje_total, tipo_origen, tipo_actual,
				   situacion_operativa_vigente, centro_almacenamiento_id, marca_id, created_by, updated_by)
				SELECT ?, ?, ?, ? = 'EN_ESPERA', 1000, 'TRACCION', 'TRACCION', ?,
				       (SELECT id FROM almacenamiento.centros_almacenamiento WHERE public_id = ?),
				       m.id, ?, ?
				FROM neumaticos.marcas_neumaticos m WHERE m.nombre = 'Fate'""",
				publicId, serie, estado, situacion, situacion, centro, editor, editor);
		if (centro != null) {
			owner.update("UPDATE almacenamiento.centros_almacenamiento SET cantidad_neumaticos_en_stock = "
					+ "cantidad_neumaticos_en_stock + 1 WHERE public_id = ?", centro);
		}
		return publicId;
	}

	private Map<String, Object> neumatico(UUID publicId) {
		return owner.queryForMap("""
				SELECT id, situacion_operativa_vigente, en_espera, slot_montado_id, servicio_reparacion_id,
				       centro_almacenamiento_id, updated_by
				FROM neumaticos.neumaticos WHERE public_id = ?""", publicId);
	}

	private Long idCentro(UUID publicId) {
		return owner.queryForObject("SELECT id FROM almacenamiento.centros_almacenamiento WHERE public_id = ?",
				Long.class, publicId);
	}

	private Integer stock(UUID centro) {
		return owner.queryForObject(
				"SELECT cantidad_neumaticos_en_stock FROM almacenamiento.centros_almacenamiento WHERE public_id = ?",
				Integer.class, centro);
	}

	private List<Map<String, Object>> eventos(UUID neumaticoPublicId, int esperados) {
		Long neumaticoId = (Long) neumatico(neumaticoPublicId).get("id");
		String consulta = """
				SELECT tipo, usuario, numero_serie_neumatico, centro_almacenamiento_id, nombre_centro_almacenamiento
				FROM trazabilidad.eventos_neumatico WHERE neumatico_id = ? ORDER BY fecha""";
		await().atMost(Duration.ofSeconds(10)).untilAsserted(
				() -> assertThat(owner.queryForList(consulta, neumaticoId)).hasSize(esperados));
		return owner.queryForList(consulta, neumaticoId);
	}

	@Test
	@DisplayName("CA5/CA6: ingresa un neumático en espera: queda en stock en el centro, suma uno y registra el "
			+ "evento con el centro, la serie y el usuario")
	void ingresaDesdeEspera() {
		UUID neumatico = insertarNeumatico("ESP-001", "NUEVO", "EN_ESPERA", null);

		NeumaticoDetalleDTO ficha = neumaticoService.ingresarACentro(neumatico, centroA, editor.toString());

		assertThat(ficha.situacionOperativaVigente()).isEqualTo(SituacionOperativa.EN_STOCK);
		assertThat(ficha.ubicacion().centroAlmacenamiento()).isEqualTo("Depósito A");
		Map<String, Object> guardado = neumatico(neumatico);
		assertThat(guardado.get("situacion_operativa_vigente")).isEqualTo("EN_STOCK");
		assertThat(guardado.get("en_espera")).isEqualTo(false);
		assertThat(guardado.get("centro_almacenamiento_id")).isEqualTo(idCentro(centroA));
		assertThat(guardado.get("slot_montado_id")).isNull();
		assertThat(guardado.get("servicio_reparacion_id")).isNull();
		assertThat(guardado.get("updated_by")).isEqualTo(editor);
		assertThat(stock(centroA)).isOne();
		assertThat(owner.queryForObject("SELECT updated_by FROM almacenamiento.centros_almacenamiento "
				+ "WHERE public_id = ?", UUID.class, centroA)).isEqualTo(editor);
		assertThat(eventos(neumatico, 1)).containsExactly(Map.of(
				"tipo", "ENVIO_STOCK",
				"usuario", editor.toString(),
				"numero_serie_neumatico", "ESP-001",
				"centro_almacenamiento_id", idCentro(centroA),
				"nombre_centro_almacenamiento", "Depósito A"));
	}

	@Test
	@DisplayName("CA8: traslada un neumático en stock de otro centro: el destino suma uno, el origen resta uno y "
			+ "hay un único evento")
	void trasladaEntreCentros() {
		UUID neumatico = insertarNeumatico("STK-001", "NUEVO", "EN_STOCK", centroA);

		neumaticoService.ingresarACentro(neumatico, centroB, editor.toString());

		assertThat(neumatico(neumatico).get("centro_almacenamiento_id")).isEqualTo(idCentro(centroB));
		assertThat(stock(centroA)).isZero();
		assertThat(stock(centroB)).isOne();
		assertThat(eventos(neumatico, 1)).singleElement().satisfies(evento -> {
			assertThat(evento.get("tipo")).isEqualTo("ENVIO_STOCK");
			assertThat(evento.get("nombre_centro_almacenamiento")).isEqualTo("Depósito B");
		});
	}

	@Test
	@DisplayName("CA7: montado, en reparación, de baja o ya en ese centro: 409 sin cambios de situación, de "
			+ "stock ni evento")
	void rechazados() {
		List<UUID> rechazados = List.of(
				insertarNeumatico("MON-001", "NUEVO_USADO", "MONTADO", null),
				insertarNeumatico("REP-001", "NUEVO_USADO", "EN_REPARACION", null),
				insertarNeumatico("BAJ-001", "DE_BAJA", "EN_ESPERA", null),
				insertarNeumatico("BAJ-002", "NUEVO_USADO", "DE_BAJA", null),
				insertarNeumatico("STK-002", "NUEVO", "EN_STOCK", centroA));

		for (UUID rechazado : rechazados) {
			assertThatThrownBy(() -> neumaticoService.ingresarACentro(rechazado, centroA, editor.toString()))
					.isInstanceOf(NeumaticoNoDisponibleException.class);
		}

		assertThat(stock(centroA)).isOne();
		assertThat(neumatico(rechazados.get(0)).get("situacion_operativa_vigente")).isEqualTo("MONTADO");
		assertThat(owner.queryForObject("SELECT count(*) FROM trazabilidad.eventos_neumatico", Integer.class))
				.isZero();
	}

	@Test
	@DisplayName("neumático inexistente o con baja lógica, centro inexistente o dado de baja: 404 sin cambios")
	void noEncontrados() {
		UUID neumatico = insertarNeumatico("ESP-002", "NUEVO", "EN_ESPERA", null);
		UUID conBaja = UUID.randomUUID();
		insertarCentro(conBaja, "Depósito cerrado", 0, 999203, true);
		UUID neumaticoConBaja = insertarNeumatico("ESP-003", "NUEVO", "EN_ESPERA", null);
		owner.update("UPDATE neumaticos.neumaticos SET deleted_at = now(), deleted_by = ? WHERE public_id = ?",
				editor, neumaticoConBaja);

		assertThatThrownBy(() -> neumaticoService.ingresarACentro(UUID.randomUUID(), centroA, editor.toString()))
				.isInstanceOf(EntidadNoEncontradaException.class);
		assertThatThrownBy(() -> neumaticoService.ingresarACentro(neumaticoConBaja, centroA, editor.toString()))
				.isInstanceOf(EntidadNoEncontradaException.class);
		assertThatThrownBy(() -> neumaticoService.ingresarACentro(neumatico, UUID.randomUUID(), editor.toString()))
				.isInstanceOf(EntidadNoEncontradaException.class);
		assertThatThrownBy(() -> neumaticoService.ingresarACentro(neumatico, conBaja, editor.toString()))
				.isInstanceOf(EntidadNoEncontradaException.class);

		assertThat(neumatico(neumatico).get("situacion_operativa_vigente")).isEqualTo("EN_ESPERA");
		assertThat(stock(conBaja)).isZero();
	}

	@Test
	@DisplayName("CA9: con el rol de base del lector no se puede ingresar: nada cambia")
	void lectorNoIngresa() {
		UUID neumatico = insertarNeumatico("ESP-004", "NUEVO", "EN_ESPERA", null);
		SecurityContextHolder.getContext().setAuthentication(autenticacion(UUID.randomUUID(), NivelAcceso.ROLE_LECTOR));

		assertThatThrownBy(() -> neumaticoService.ingresarACentro(neumatico, centroA, editor.toString()))
				.isInstanceOf(DataAccessException.class);

		assertThat(neumatico(neumatico).get("situacion_operativa_vigente")).isEqualTo("EN_ESPERA");
		assertThat(stock(centroA)).isZero();
	}

	@Test
	@DisplayName("dos ingresos simultáneos del mismo neumático a centros distintos: el stock total suma uno, no dos")
	void ingresoDoble() throws Exception {
		UUID neumatico = insertarNeumatico("ESP-005", "NUEVO", "EN_ESPERA", null);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			CountDownLatch salida = new CountDownLatch(1);
			Future<NeumaticoDetalleDTO> primero = pool.submit(ingresoA(neumatico, centroA, salida));
			Future<NeumaticoDetalleDTO> segundo = pool.submit(ingresoA(neumatico, centroB, salida));
			salida.countDown();
			primero.get(30, TimeUnit.SECONDS);
			segundo.get(30, TimeUnit.SECONDS);
		} finally {
			pool.shutdownNow();
		}

		assertThat(stock(centroA) + stock(centroB)).isOne();
		Long centroFinal = (Long) neumatico(neumatico).get("centro_almacenamiento_id");
		assertThat(stock(centroFinal.equals(idCentro(centroA)) ? centroA : centroB)).isOne();
		assertThat(eventos(neumatico, 2)).hasSize(2);
	}

	private Callable<NeumaticoDetalleDTO> ingresoA(UUID neumatico, UUID centro, CountDownLatch salida) {
		return () -> {
			SecurityContextHolder.getContext().setAuthentication(autenticacion(editor, NivelAcceso.ROLE_EDITOR));
			try {
				salida.await();
				return neumaticoService.ingresarACentro(neumatico, centro, editor.toString());
			} finally {
				SecurityContextHolder.clearContext();
			}
		};
	}

	@Test
	@DisplayName("la base exige el centro en los eventos de stock y solo en ellos")
	void restriccionDelEvento() {
		String insert = """
				INSERT INTO trazabilidad.eventos_neumatico
				  (id, tipo, fecha, usuario, neumatico_id, centro_almacenamiento_id, nombre_centro_almacenamiento)
				VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), ?, now(), 'u', 1, ?, ?)""";

		assertThatThrownBy(() -> owner.update(insert, "ENVIO_STOCK", null, null))
				.isInstanceOf(DataAccessException.class);
		assertThatThrownBy(() -> owner.update(insert, "ENVIO_STOCK", 1L, null))
				.isInstanceOf(DataAccessException.class);
		assertThatThrownBy(() -> owner.update(insert, "COMPRA", 1L, "Depósito"))
				.isInstanceOf(DataAccessException.class);
		assertThat(owner.update(insert, "ENVIO_STOCK", 1L, "Depósito")).isOne();
		assertThat(owner.update(insert, "OTROS", null, null)).isOne();
	}

}
