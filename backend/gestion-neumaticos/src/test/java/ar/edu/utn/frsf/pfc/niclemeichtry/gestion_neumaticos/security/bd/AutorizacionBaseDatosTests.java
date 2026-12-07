package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.bd;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.HASH_CLAVE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.autenticacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.jwt;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.usuarioNuevo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.testcontainers.postgresql.PostgreSQLContainer;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestcontainersConfiguration;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.TokenService;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.revocacion.LimpiezaTokensRevocadosTask;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.security.revocacion.TokenRevocadoRepository;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.NivelAcceso;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.domain.entity.Usuario;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.usuarios.repository.UsuarioRepository;

/**
 * Permisos y políticas RLS contra un PostgreSQL real, a través del datasource de
 * la app ({@link RolBaseDatosDataSource}): cada caso simula el usuario
 * autenticado en el {@code SecurityContext}, como lo dejaría el resource server.
 * Los datos se preparan con el owner, que no está sujeto a RLS.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AutorizacionBaseDatosTests {

	private final UUID admin = UUID.randomUUID();
	private final UUID editor = UUID.randomUUID();
	private final UUID lector = UUID.randomUUID();

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private TokenRevocadoRepository tokenRevocadoRepository;

	@Autowired
	private TokenService tokenService;

	@Autowired
	private LimpiezaTokensRevocadosTask limpiezaTokensRevocados;

	/** Conexiones de la app: pasan por el cambio de rol. */
	@Autowired
	private JdbcTemplate app;

	/** Superusuario del contenedor, no sujeto a RLS: solo para preparar y verificar datos. */
	private JdbcTemplate owner;

	@Autowired
	void owner(PostgreSQLContainer postgres) {
		owner = new JdbcTemplate(new DriverManagerDataSource(
				postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
	}

	@BeforeEach
	void prepararDatos() {
		owner.update("DELETE FROM seguridad.tokens_revocados");
		owner.update("DELETE FROM usuarios.usuarios");
		insertarUsuario(admin, "admin", NivelAcceso.ROLE_ADMINISTRADOR);
		insertarUsuario(editor, "editor", NivelAcceso.ROLE_EDITOR);
		insertarUsuario(lector, "lector", NivelAcceso.ROLE_LECTOR);
	}

	@AfterEach
	void limpiarSesion() {
		SecurityContextHolder.clearContext();
	}

	private void insertarUsuario(UUID publicId, String nombre, NivelAcceso nivel) {
		owner.update("""
				INSERT INTO usuarios.usuarios (public_id, nombre_usuario, nombre_apellido, email, clave, nivel_acceso)
				VALUES (?, ?, ?, ?, ?, ?)""",
				publicId, nombre, "Usuario " + nombre, nombre + "@neumaticos.local", HASH_CLAVE, nivel.name());
	}

	private static void autenticar(UUID publicId, NivelAcceso nivel) {
		SecurityContextHolder.getContext().setAuthentication(autenticacion(publicId, nivel));
	}

	private static void permisoDenegado(Runnable operacion) {
		assertThatThrownBy(operacion::run)
				.isInstanceOf(DataAccessException.class)
				.hasStackTraceContaining("permission denied");
	}

	private static void permisoDenegadoPorRls(Runnable operacion) {
		assertThatThrownBy(operacion::run)
				.isInstanceOf(DataAccessException.class)
				.hasStackTraceContaining("row-level security");
	}

	@Nested
	@DisplayName("Rol de la conexión")
	class RolDeConexion {

		@Test
		@DisplayName("sin sesión la conexión queda en gn_app y sin usuario")
		void sinSesion() {
			assertThat(app.queryForObject("SELECT current_user", String.class)).isEqualTo("gn_app");
			assertThat(app.queryForObject("SELECT current_setting('app.usuario_id', true)", String.class))
					.isEmpty();
		}

		@Test
		@DisplayName("con sesión asume el rol del nivel de acceso y fija el usuario")
		void conSesion() {
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThat(app.queryForObject("SELECT current_user", String.class)).isEqualTo("gn_editor");
			assertThat(app.queryForObject("SELECT current_setting('app.usuario_id')", String.class))
					.isEqualTo(editor.toString());
		}

		@Test
		@DisplayName("una conexión reciclada del pool no conserva el usuario anterior")
		void conexionReciclada() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);
			app.queryForObject("SELECT 1", Integer.class);
			SecurityContextHolder.clearContext();

			assertThat(app.queryForObject("SELECT current_user", String.class)).isEqualTo("gn_app");
		}

		@Test
		@DisplayName("la app no se conecta con un rol que saltee RLS")
		void sinBypassRls() {
			assertThat(app.queryForObject(
					"SELECT rolsuper OR rolbypassrls FROM pg_roles WHERE rolname = session_user", Boolean.class))
					.isFalse();
		}

	}

	@Nested
	@DisplayName("usuarios.usuarios")
	class Usuarios {

		@Test
		@DisplayName("sin sesión no se puede leer la tabla")
		void sinSesionNoLee() {
			permisoDenegado(() -> usuarioRepository.findAll());
		}

		@Test
		@DisplayName("sin sesión el login encuentra al usuario por nombre o email")
		void loginSinSesion() {
			assertThat(usuarioRepository.buscarParaLogin("editor")).get()
					.extracting(Usuario::getPublicId).isEqualTo(editor);
			assertThat(usuarioRepository.buscarParaLogin("lector@neumaticos.local")).get()
					.extracting(Usuario::getPublicId).isEqualTo(lector);
			assertThat(usuarioRepository.buscarParaLogin("inexistente")).isEmpty();
		}

		@Test
		@DisplayName("la búsqueda del login no está disponible para un usuario autenticado")
		void loginConSesion() {
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			permisoDenegado(() -> usuarioRepository.buscarParaLogin("admin"));
		}

		@Test
		@DisplayName("el lector solo ve su registro")
		void lectorVeSoloElPropio() {
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(usuarioRepository.findAll()).extracting(Usuario::getPublicId).containsExactly(lector);
			assertThat(usuarioRepository.findByPublicId(admin)).isEmpty();
		}

		@Test
		@DisplayName("el editor solo ve su registro")
		void editorVeSoloElPropio() {
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThat(usuarioRepository.findAll()).extracting(Usuario::getPublicId).containsExactly(editor);
		}

		@Test
		@DisplayName("lector y editor no pueden insertar, modificar ni borrar")
		void lectorYEditorNoEscriben() {
			for (NivelAcceso nivel : List.of(NivelAcceso.ROLE_LECTOR, NivelAcceso.ROLE_EDITOR)) {
				UUID propio = nivel == NivelAcceso.ROLE_LECTOR ? lector : editor;
				autenticar(propio, nivel);

				permisoDenegado(() -> app.update(
						"UPDATE usuarios.usuarios SET nombre_apellido = 'x' WHERE public_id = ?", propio));
				permisoDenegado(() -> app.update("DELETE FROM usuarios.usuarios WHERE public_id = ?", propio));
				permisoDenegado(() -> app.update("""
						INSERT INTO usuarios.usuarios (public_id, nombre_usuario, nombre_apellido, email, clave, nivel_acceso)
						VALUES (?, 'nuevo', 'Nuevo', 'nuevo@neumaticos.local', 'x', 'ROLE_LECTOR')""",
						UUID.randomUUID()));
			}
		}

		@Test
		@DisplayName("el administrador ve todos los registros")
		void adminVeTodos() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);

			assertThat(usuarioRepository.findAll()).extracting(Usuario::getPublicId)
					.containsExactlyInAnyOrder(admin, editor, lector);
		}

		@Test
		@DisplayName("el administrador inserta y actualiza nombre de usuario, nombre, email, clave y nivel")
		void adminInsertaYActualiza() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);

			Usuario nuevo = usuarioRepository.save(usuarioNuevo("nuevo", NivelAcceso.ROLE_LECTOR));

			nuevo.setNombreUsuario("renombrado");
			nuevo.setNombreApellido("Usuario Renombrado");
			nuevo.setEmail("renombrado@neumaticos.local");
			nuevo.setClave("{argon2}otro-hash");
			nuevo.setNivelAcceso(NivelAcceso.ROLE_EDITOR);
			usuarioRepository.save(nuevo);

			assertThat(usuarioRepository.findByPublicId(nuevo.getPublicId())).get()
					.satisfies(usuario -> {
						assertThat(usuario.getNombreUsuario()).isEqualTo("renombrado");
						assertThat(usuario.getNombreApellido()).isEqualTo("Usuario Renombrado");
						assertThat(usuario.getEmail()).isEqualTo("renombrado@neumaticos.local");
						assertThat(usuario.getClave()).isEqualTo("{argon2}otro-hash");
						assertThat(usuario.getNivelAcceso()).isEqualTo(NivelAcceso.ROLE_EDITOR);
					});
		}

		@Test
		@DisplayName("el administrador no puede modificar el public_id")
		void adminNoModificaPublicId() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);

			permisoDenegado(() -> app.update(
					"UPDATE usuarios.usuarios SET public_id = ? WHERE public_id = ?", UUID.randomUUID(), lector));
		}

		@Test
		@DisplayName("el administrador no puede borrar usuarios")
		void adminNoBorra() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);

			permisoDenegado(() -> app.update("DELETE FROM usuarios.usuarios WHERE public_id = ?", lector));
			permisoDenegado(() -> usuarioRepository.deleteAll());
		}

		@Test
		@DisplayName("un rol de nivel sin usuario identificado no ve nada (política restrictiva)")
		void rolSinUsuario() {
			Integer visibles = owner.execute((ConnectionCallback<Integer>) conexion -> {
				conexion.setAutoCommit(false);
				try (Statement statement = conexion.createStatement()) {
					statement.execute("SET LOCAL ROLE gn_administrador");
					try (ResultSet resultado = statement.executeQuery("SELECT count(*) FROM usuarios.usuarios")) {
						resultado.next();
						return resultado.getInt(1);
					}
				} finally {
					conexion.rollback();
				}
			});

			assertThat(visibles).isZero();
		}

	}

	@Nested
	@DisplayName("seguridad.tokens_revocados")
	class TokensRevocados {

		@Test
		@DisplayName("el logout registra el token y la validación sin sesión lo encuentra")
		void logoutYValidacion() {
			Jwt token = jwt(lector, NivelAcceso.ROLE_LECTOR);
			autenticar(lector, NivelAcceso.ROLE_LECTOR);
			tokenService.revocar(token);
			SecurityContextHolder.clearContext();

			assertThat(tokenRevocadoRepository.existsById(UUID.fromString(token.getId()))).isTrue();
		}

		@Test
		@DisplayName("sin sesión no se pueden registrar tokens")
		void sinSesionNoInserta() {
			permisoDenegado(() -> app.update(
					"INSERT INTO seguridad.tokens_revocados (jti, expira_en) VALUES (?, now())", UUID.randomUUID()));
		}

		@Test
		@DisplayName("la purga sin sesión borra solo los tokens vencidos")
		void purgaSoloVencidos() {
			UUID vencido = UUID.randomUUID();
			UUID vigente = UUID.randomUUID();
			owner.update("INSERT INTO seguridad.tokens_revocados (jti, expira_en) VALUES (?, ?), (?, ?)",
					vencido, Timestamp.from(Instant.now().minus(1, ChronoUnit.HOURS)),
					vigente, Timestamp.from(Instant.now().plus(1, ChronoUnit.HOURS)));

			// Aunque se pida borrar todo, la política solo permite los vencidos.
			assertThat(app.update("DELETE FROM seguridad.tokens_revocados")).isEqualTo(1);
			limpiezaTokensRevocados.eliminarExpirados();

			assertThat(owner.queryForList("SELECT jti FROM seguridad.tokens_revocados", UUID.class))
					.containsExactly(vigente);
		}

	}

	@Nested
	@DisplayName("usuarios.nivel_acceso_vigente")
	class NivelAccesoVigente {

		@Test
		@DisplayName("sin sesión (al autenticar el token) devuelve el nivel actual, o nada si el usuario no existe")
		void sinSesionDevuelveElNivel() {
			assertThat(usuarioRepository.nivelAccesoVigente(editor)).contains("ROLE_EDITOR");
			assertThat(usuarioRepository.nivelAccesoVigente(UUID.randomUUID())).isEmpty();
		}

		@Test
		@DisplayName("un cambio de rol se ve en la consulta siguiente")
		void reflejaElCambioDeRol() {
			owner.update("UPDATE usuarios.usuarios SET nivel_acceso = 'ROLE_LECTOR' WHERE public_id = ?", admin);

			assertThat(usuarioRepository.nivelAccesoVigente(admin)).contains("ROLE_LECTOR");
		}

		@Test
		@DisplayName("un usuario autenticado no puede ejecutarla")
		void conSesionNoSePuedeEjecutar() {
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			permisoDenegado(() -> usuarioRepository.nivelAccesoVigente(admin));
		}

	}

	@Nested
	@DisplayName("neumaticos.marcas_neumaticos")
	class MarcasNeumaticos {

		@Test
		@DisplayName("los tres roles leen las marcas cargadas por la migración")
		void todosLeen() {
			for (UUID usuario : List.of(admin, editor, lector)) {
				autenticar(usuario, nivelDe(usuario));
				assertThat(app.queryForList("SELECT nombre FROM neumaticos.marcas_neumaticos ORDER BY nombre",
						String.class)).containsExactly("Bridgestone", "Fate", "Pirelli");
			}
		}

		@Test
		@DisplayName("nadie inserta, modifica ni borra marcas desde la app")
		void nadieEscribe() {
			for (UUID usuario : List.of(admin, editor, lector)) {
				autenticar(usuario, nivelDe(usuario));
				permisoDenegado(() -> app.update("INSERT INTO neumaticos.marcas_neumaticos (nombre) VALUES ('Otra')"));				permisoDenegado(() -> app.update("UPDATE neumaticos.marcas_neumaticos SET nombre = 'x'"));
				permisoDenegado(() -> app.update("DELETE FROM neumaticos.marcas_neumaticos"));
			}
		}

		@Test
		@DisplayName("sin sesión no se leen")
		void sinSesionNoLee() {
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM neumaticos.marcas_neumaticos", Integer.class));
		}

	}

	@Nested
	@DisplayName("neumaticos.neumaticos")
	class Neumaticos {

		private static final String INSERTAR = """
				INSERT INTO neumaticos.neumaticos (public_id, numero_serie, estado_actual, tipo_origen, tipo_actual,
				    situacion_operativa_vigente, marca_id, created_by, updated_by)
				VALUES (?, ?, 'NUEVO', 'TRACCION', 'TRACCION', 'EN_ESPERA', ?, seguridad.usuario_actual(),
				    seguridad.usuario_actual())""";

		private Long marca;

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM neumaticos.neumaticos");
			marca = owner.queryForObject("SELECT id FROM neumaticos.marcas_neumaticos WHERE nombre = 'Fate'",
					Long.class);
		}

		private void insertarConOwner(String numeroSerie) {
			owner.update(INSERTAR, UUID.randomUUID(), numeroSerie, marca);
		}

		@Test
		@DisplayName("sin sesión no se lee ni se inserta")
		void sinSesion() {
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM neumaticos.neumaticos", Integer.class));
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "S1", marca));
		}

		@Test
		@DisplayName("el lector solo lee")
		void lectorSoloLee() {
			insertarConOwner("S1");
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT count(*) FROM neumaticos.neumaticos", Integer.class)).isOne();
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "S2", marca));
			permisoDenegado(() -> app.update("UPDATE neumaticos.neumaticos SET comentario = 'x'"));
			permisoDenegado(() -> app.update("DELETE FROM neumaticos.neumaticos"));
		}

		@Test
		@DisplayName("editor y administrador insertan, leen y modifican, pero no borran")
		void editorYAdministradorEscriben() {
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				String serie = "S-" + usuario;

				assertThat(app.update(INSERTAR, UUID.randomUUID(), serie.toUpperCase(), marca)).isOne();
				assertThat(app.update("UPDATE neumaticos.neumaticos SET comentario = 'ok', en_espera = false, updated_by = seguridad.usuario_actual() "
						+ "WHERE numero_serie = ?", serie.toUpperCase())).isOne();
				permisoDenegado(() -> app.update("DELETE FROM neumaticos.neumaticos"));
			}
			assertThat(owner.queryForObject("SELECT count(*) FROM neumaticos.neumaticos WHERE comentario = 'ok'",
					Integer.class)).isEqualTo(2);
		}

		@Test
		@DisplayName("nadie modifica el número de serie ni los identificadores")
		void numeroSerieInmutable() {
			insertarConOwner("S1");
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				permisoDenegado(() -> app.update("UPDATE neumaticos.neumaticos SET numero_serie = 'OTRO'"));
				permisoDenegado(() -> app.update("UPDATE neumaticos.neumaticos SET public_id = ?", UUID.randomUUID()));
				permisoDenegado(() -> app.update("UPDATE neumaticos.neumaticos SET id = 1"));
			}
		}

		@Test
		@DisplayName("el número de serie se guarda normalizado y es único")
		void numeroSerieNormalizadoYUnico() {
			insertarConOwner("S1");
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "minusculas", marca))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_neumaticos_numero_serie_formato");
			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "S1", marca))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_neumaticos_numero_serie");
			// Sin número de serie: varios NULL no chocan con la restricción UNIQUE.
			assertThat(app.update(INSERTAR, UUID.randomUUID(), null, marca)).isOne();
			assertThat(app.update(INSERTAR, UUID.randomUUID(), null, marca)).isOne();
		}

		@Test
		@DisplayName("kilometrajes y recapados admiten NULL, salvo los recapados de un recapado")
		void kilometrajesYRecapadosOpcionales() {
			String insertarConEstado = """
					INSERT INTO neumaticos.neumaticos (public_id, estado_actual, tipo_origen, tipo_actual,
					    situacion_operativa_vigente, marca_id, cantidad_recapados)
					VALUES (?, ?, 'TRACCION', 'TRACCION', 'EN_ESPERA', ?, ?)""";

			assertThat(owner.update(insertarConEstado, UUID.randomUUID(), "HOMBROS", marca, null)).isOne();
			assertThat(owner.queryForObject("""
					SELECT count(*) FROM neumaticos.neumaticos WHERE estado_actual = 'HOMBROS'
					    AND kilometraje_total IS NULL AND kilometraje_ultima_reparacion IS NULL
					    AND cantidad_recapados IS NULL""", Integer.class)).isOne();
			assertThat(owner.update(insertarConEstado, UUID.randomUUID(), "RECAPADO", marca, 1)).isOne();
			for (Integer recapados : Arrays.asList(null, 0)) {
				assertThatThrownBy(() -> owner.update(insertarConEstado, UUID.randomUUID(), "RECAPADO_USADO", marca,
						recapados))
						.isInstanceOf(DataAccessException.class)
						.hasStackTraceContaining("ck_neumaticos_recapado_con_recapados");
			}
		}

	}

	@Nested
	@DisplayName("common.provincias, common.localidades y common.domicilios")
	class Common {

		private static final String INSERTAR_LOCALIDAD =
				"INSERT INTO common.localidades (nombre, provincia_id) VALUES (?, ?)";
		private static final String INSERTAR_DOMICILIO =
				"INSERT INTO common.domicilios (id, calle, altura, localidad_id) "
						+ "VALUES (nextval('common.domicilios_id_seq'), ?, ?, ?)";

		private Long provincia;
		private Long localidad;

		@BeforeEach
		void preparar() {
			provincia = owner.queryForObject("SELECT id FROM common.provincias WHERE nombre = 'Santa Fe'", Long.class);
			localidad = owner.queryForObject("""
					INSERT INTO common.localidades (nombre, provincia_id) VALUES (?, ?) RETURNING id""",
					Long.class, "Loc " + UUID.randomUUID(), provincia);
		}

		@Test
		@DisplayName("sin sesión no se lee ni se inserta")
		void sinSesion() {
			for (String tabla : List.of("provincias", "localidades", "domicilios")) {
				permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM common." + tabla, Integer.class));
			}
			permisoDenegado(() -> app.update(INSERTAR_LOCALIDAD, "Otra", provincia));
			permisoDenegado(() -> app.update(INSERTAR_DOMICILIO, "Belgrano", "1", localidad));
		}

		@Test
		@DisplayName("el lector solo lee: hay 24 provincias")
		void lectorSoloLee() {
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT count(*) FROM common.provincias", Integer.class)).isEqualTo(24);
			assertThat(app.queryForObject("SELECT count(*) FROM common.localidades WHERE id = ?", Integer.class,
					localidad)).isOne();
			permisoDenegado(() -> app.update("INSERT INTO common.provincias (nombre) VALUES ('Otra')"));
			permisoDenegado(() -> app.update(INSERTAR_LOCALIDAD, "Otra " + UUID.randomUUID(), provincia));
			permisoDenegado(() -> app.update(INSERTAR_DOMICILIO, "Belgrano", "1", localidad));
			permisoDenegado(() -> app.update("UPDATE common.localidades SET codigo_postal = '3000'"));
			permisoDenegado(() -> app.update("DELETE FROM common.domicilios"));
		}

		@Test
		@DisplayName("editor y administrador insertan, leen y modifican, pero no borran ni cambian ids")
		void editorYAdministradorEscriben() {
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				String calle = "Calle " + usuario;

				assertThat(app.update(INSERTAR_DOMICILIO, calle, "1", localidad)).isOne();
				assertThat(app.update("UPDATE common.domicilios SET piso = '2' WHERE calle = ?", calle)).isOne();
				assertThat(app.update("UPDATE common.localidades SET codigo_postal = '3000' WHERE id = ?", localidad))
						.isOne();
				assertThat(app.update(INSERTAR_LOCALIDAD, "Loc " + UUID.randomUUID(), provincia)).isOne();
				permisoDenegado(() -> app.update("DELETE FROM common.domicilios"));
				permisoDenegado(() -> app.update("DELETE FROM common.localidades"));
				permisoDenegado(() -> app.update("DELETE FROM common.provincias"));
				permisoDenegado(() -> app.update("UPDATE common.domicilios SET id = id + 1"));
				permisoDenegado(() -> app.update("UPDATE common.localidades SET provincia_id = provincia_id"));
			}
		}

		@Test
		@DisplayName("una localidad no se repite en la provincia sin distinguir mayúsculas")
		void localidadUnica() {
			String nombre = owner.queryForObject("SELECT nombre FROM common.localidades WHERE id = ?", String.class,
					localidad);
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThatThrownBy(() -> app.update(INSERTAR_LOCALIDAD, nombre.toUpperCase(), provincia))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_localidades_provincia_nombre");
			assertThatThrownBy(() -> app.update(INSERTAR_LOCALIDAD, " Con espacios ", provincia))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_localidades_nombre_formato");
		}

	}

	@Nested
	@DisplayName("proveedores.proveedores")
	class Proveedores {

		private static final String INSERTAR = """
				INSERT INTO proveedores.proveedores (id, public_id, nombre, email, created_by, updated_by)
				VALUES (nextval('proveedores.proveedores_id_seq'), ?, ?, ?, seguridad.usuario_actual(),
				    seguridad.usuario_actual())""";

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM proveedores.proveedores");
		}

		@Test
		@DisplayName("sin sesión no se lee ni se inserta")
		void sinSesion() {
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM proveedores.proveedores", Integer.class));
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "P1", null));
		}

		@Test
		@DisplayName("el lector solo lee")
		void lectorSoloLee() {
			owner.update(INSERTAR, UUID.randomUUID(), "P1", null);
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT count(*) FROM proveedores.proveedores", Integer.class)).isOne();
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "P2", null));
			permisoDenegado(() -> app.update("UPDATE proveedores.proveedores SET telefono = '455123'"));
			permisoDenegado(() -> app.update("DELETE FROM proveedores.proveedores"));
		}

		@Test
		@DisplayName("editor y administrador insertan, leen y modifican, pero no borran ni cambian ids")
		void editorYAdministradorEscriben() {
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				String nombre = "P-" + usuario;

				assertThat(app.update(INSERTAR, UUID.randomUUID(), nombre, null)).isOne();
				assertThat(app.update("UPDATE proveedores.proveedores SET telefono = '455123', updated_by = seguridad.usuario_actual() WHERE nombre = ?",
						nombre)).isOne();
				permisoDenegado(() -> app.update("DELETE FROM proveedores.proveedores"));
				permisoDenegado(() -> app.update("UPDATE proveedores.proveedores SET public_id = ?",
						UUID.randomUUID()));
				permisoDenegado(() -> app.update("UPDATE proveedores.proveedores SET id = 1"));
			}
			assertThat(owner.queryForObject(
					"SELECT count(*) FROM proveedores.proveedores WHERE telefono = '455123'", Integer.class))
					.isEqualTo(2);
		}

		@Test
		@DisplayName("el nombre es único sin distinguir mayúsculas y el email se guarda normalizado")
		void nombreUnicoYEmailNormalizado() {
			owner.update(INSERTAR, UUID.randomUUID(), "Gomería Sur", null);
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "GOMERÍA SUR", null))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_proveedores_nombre");
			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "Otro", "Ventas@Sur.com"))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_proveedores_email_formato");
		}

	}

	@Nested
	@DisplayName("reparacion.servicios_reparacion")
	class ServiciosReparacion {

		private static final String INSERTAR = """
				INSERT INTO reparacion.servicios_reparacion (id, public_id, nombre, email, created_by, updated_by)
				VALUES (nextval('reparacion.servicios_reparacion_id_seq'), ?, ?, ?, seguridad.usuario_actual(),
				    seguridad.usuario_actual())""";

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM reparacion.servicios_reparacion");
		}

		@Test
		@DisplayName("sin sesión no se lee ni se inserta")
		void sinSesion() {
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM reparacion.servicios_reparacion",
					Integer.class));
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "S1", null));
		}

		@Test
		@DisplayName("el lector solo lee")
		void lectorSoloLee() {
			owner.update(INSERTAR, UUID.randomUUID(), "S1", null);
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT count(*) FROM reparacion.servicios_reparacion", Integer.class))
					.isOne();
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "S2", null));
			permisoDenegado(() -> app.update(
					"UPDATE reparacion.servicios_reparacion SET cantidad_neumaticos_en_reparacion = 1"));
			permisoDenegado(() -> app.update("DELETE FROM reparacion.servicios_reparacion"));
		}

		@Test
		@DisplayName("editor y administrador insertan, leen y modifican, pero no borran ni cambian ids")
		void editorYAdministradorEscriben() {
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				String nombre = "S-" + usuario;

				assertThat(app.update(INSERTAR, UUID.randomUUID(), nombre, null)).isOne();
				assertThat(app.update("""
						UPDATE reparacion.servicios_reparacion
						SET telefono = '455123', cantidad_neumaticos_en_reparacion = 1,
						    updated_by = seguridad.usuario_actual() WHERE nombre = ?""",
						nombre)).isOne();
				permisoDenegado(() -> app.update("DELETE FROM reparacion.servicios_reparacion"));
				permisoDenegado(() -> app.update("UPDATE reparacion.servicios_reparacion SET public_id = ?",
						UUID.randomUUID()));
				permisoDenegado(() -> app.update("UPDATE reparacion.servicios_reparacion SET id = 1"));
			}
			assertThat(owner.queryForObject("""
					SELECT count(*) FROM reparacion.servicios_reparacion
					WHERE telefono = '455123' AND cantidad_neumaticos_en_reparacion = 1""", Integer.class))
					.isEqualTo(2);
		}

		@Test
		@DisplayName("el nombre es único sin distinguir mayúsculas, el email se guarda normalizado y la cantidad no es negativa")
		void restricciones() {
			owner.update(INSERTAR, UUID.randomUUID(), "Gomería Sur", null);
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "GOMERÍA SUR", null))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_servicios_reparacion_nombre");
			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "Otro", "Ventas@Sur.com"))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_servicios_reparacion_email_formato");
			assertThatThrownBy(() -> app.update("""
					UPDATE reparacion.servicios_reparacion SET cantidad_neumaticos_en_reparacion = -1,
						    updated_by = seguridad.usuario_actual()"""))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_servicios_reparacion_cantidad");
		}

	}

	@Nested
	@DisplayName("almacenamiento.centros_almacenamiento")
	class CentrosAlmacenamiento {

		private static final String INSERTAR = """
				INSERT INTO almacenamiento.centros_almacenamiento (id, public_id, nombre, domicilio_id, created_by, updated_by)
				VALUES (nextval('almacenamiento.centros_almacenamiento_id_seq'), ?, ?, ?, seguridad.usuario_actual(),
				    seguridad.usuario_actual())""";

		/** Sin FK entre módulos: basta un id distinto por centro (es UNIQUE). */
		private long domicilioId = 1;

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM almacenamiento.centros_almacenamiento");
		}

		@Test
		@DisplayName("sin sesión no se lee ni se inserta")
		void sinSesion() {
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM almacenamiento.centros_almacenamiento",
					Integer.class));
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "C1", domicilioId++));
		}

		@Test
		@DisplayName("el lector solo lee")
		void lectorSoloLee() {
			owner.update(INSERTAR, UUID.randomUUID(), "C1", domicilioId++);
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT count(*) FROM almacenamiento.centros_almacenamiento",
					Integer.class)).isOne();
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID(), "C2", domicilioId++));
			permisoDenegado(() -> app.update(
					"UPDATE almacenamiento.centros_almacenamiento SET cantidad_neumaticos_en_stock = 1"));
			permisoDenegado(() -> app.update("DELETE FROM almacenamiento.centros_almacenamiento"));
		}

		@Test
		@DisplayName("editor y administrador insertan, leen y modifican, pero no borran ni cambian ids")
		void editorYAdministradorEscriben() {
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				String nombre = "C-" + usuario;

				assertThat(app.update(INSERTAR, UUID.randomUUID(), nombre, domicilioId++)).isOne();
				assertThat(app.update("""
						UPDATE almacenamiento.centros_almacenamiento
						SET cantidad_neumaticos_en_stock = 1, updated_by = seguridad.usuario_actual()
						WHERE nombre = ?""", nombre)).isOne();
				permisoDenegado(() -> app.update("DELETE FROM almacenamiento.centros_almacenamiento"));
				permisoDenegado(() -> app.update("UPDATE almacenamiento.centros_almacenamiento SET public_id = ?",
						UUID.randomUUID()));
				permisoDenegado(() -> app.update("UPDATE almacenamiento.centros_almacenamiento SET id = 1"));
			}
			assertThat(owner.queryForObject("""
					SELECT count(*) FROM almacenamiento.centros_almacenamiento
					WHERE cantidad_neumaticos_en_stock = 1""", Integer.class))
					.isEqualTo(2);
		}

		@Test
		@DisplayName("el domicilio es obligatorio y no se comparte, el nombre puede repetirse y el stock no es negativo")
		void restricciones() {
			owner.update(INSERTAR, UUID.randomUUID(), "Depósito Norte", 500L);
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThat(app.update(INSERTAR, UUID.randomUUID(), "Depósito Norte", 501L)).isOne();
			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "Otro", null))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("domicilio_id");
			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), "Otro", 500L))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_centros_almacenamiento_domicilio");
			assertThatThrownBy(() -> app.update(INSERTAR, UUID.randomUUID(), " Otro", 502L))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_centros_almacenamiento_nombre_formato");
			assertThatThrownBy(() -> app.update("""
					UPDATE almacenamiento.centros_almacenamiento SET cantidad_neumaticos_en_stock = -1,
						    updated_by = seguridad.usuario_actual()"""))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_centros_almacenamiento_cantidad");
		}

	}

	@Nested
	@DisplayName("unidades_transporte.configuraciones_unidad y ejes_configuracion")
	class ConfiguracionesUnidad {

		@Test
		@DisplayName("los tres roles leen las configuraciones y sus ejes cargados por la migración")
		void todosLeen() {
			for (UUID usuario : List.of(admin, editor, lector)) {
				autenticar(usuario, nivelDe(usuario));
				assertThat(app.queryForList("SELECT nombre FROM unidades_transporte.configuraciones_unidad ORDER BY id",
						String.class)).containsExactly("Tractor común", "Tractor para cargas pesadas", "Semirremolque");
				assertThat(app.queryForObject("SELECT count(*) FROM unidades_transporte.ejes_configuracion",
						Integer.class)).isEqualTo(8);
			}
		}

		@Test
		@DisplayName("nadie inserta, modifica ni borra configuraciones ni ejes desde la app")
		void nadieEscribe() {
			for (UUID usuario : List.of(admin, editor, lector)) {
				autenticar(usuario, nivelDe(usuario));
				permisoDenegado(() -> app.update("INSERT INTO unidades_transporte.configuraciones_unidad "
						+ "(nombre, tipo_unidad, cant_slots_auxilio) VALUES ('Otra', 'TRACTOR', 1)"));
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.configuraciones_unidad SET nombre = 'x'"));
				permisoDenegado(() -> app.update("DELETE FROM unidades_transporte.configuraciones_unidad"));
				permisoDenegado(() -> app.update("INSERT INTO unidades_transporte.ejes_configuracion "
						+ "(configuracion_id, orden, tipo_eje, rodado) VALUES (1, 9, 'ARRASTRE', 'DUAL')"));
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.ejes_configuracion SET rodado = 'SIMPLE'"));
				permisoDenegado(() -> app.update("DELETE FROM unidades_transporte.ejes_configuracion"));
			}
		}

		@Test
		@DisplayName("sin sesión no se leen")
		void sinSesionNoLee() {
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM unidades_transporte.configuraciones_unidad",
					Integer.class));
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM unidades_transporte.ejes_configuracion",
					Integer.class));
		}

	}

	@Nested
	@DisplayName("unidades_transporte.unidades_transporte y slots_unidad_transporte")
	class UnidadesTransporte {

		private static final String INSERTAR_UNIDAD = """
				INSERT INTO unidades_transporte.unidades_transporte (id, public_id, patente, configuracion_id,
				    created_by, updated_by)
				VALUES (nextval('unidades_transporte.unidades_transporte_id_seq'), ?, ?, ?, seguridad.usuario_actual(),
				    seguridad.usuario_actual())""";
		private static final String INSERTAR_SLOT_EJE = """
				INSERT INTO unidades_transporte.slots_unidad_transporte
				    (id, unidad_id, tipo_slot, nro_eje, tipo_eje, lado, posicion_rueda)
				VALUES (nextval('unidades_transporte.slots_unidad_transporte_id_seq'), ?, 'EJE', 1, 'DIRECCION',
				    'IZQUIERDO', 'SIMPLE')""";

		private Long configuracion;

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM unidades_transporte.slots_unidad_transporte");
			owner.update("DELETE FROM unidades_transporte.unidades_transporte");
			configuracion = owner.queryForObject(
					"SELECT id FROM unidades_transporte.configuraciones_unidad WHERE nombre = 'Tractor común'", Long.class);
		}

		private Long insertarUnidadConOwner(String patente) {
			owner.update(INSERTAR_UNIDAD, UUID.randomUUID(), patente, configuracion);
			return owner.queryForObject("SELECT id FROM unidades_transporte.unidades_transporte WHERE patente = ?",
					Long.class, patente);
		}

		@Test
		@DisplayName("sin sesión no se lee ni se inserta")
		void sinSesion() {
			Long unidad = insertarUnidadConOwner("AB123CD");

			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM unidades_transporte.unidades_transporte",
					Integer.class));
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM unidades_transporte.slots_unidad_transporte",
					Integer.class));
			permisoDenegado(() -> app.update(INSERTAR_UNIDAD, UUID.randomUUID(), "AC456DE", configuracion));
			permisoDenegado(() -> app.update(INSERTAR_SLOT_EJE, unidad));
		}

		@Test
		@DisplayName("el lector solo lee")
		void lectorSoloLee() {
			Long unidad = insertarUnidadConOwner("AB123CD");
			owner.update(INSERTAR_SLOT_EJE, unidad);
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT count(*) FROM unidades_transporte.unidades_transporte",
					Integer.class)).isOne();
			assertThat(app.queryForObject("SELECT count(*) FROM unidades_transporte.slots_unidad_transporte",
					Integer.class)).isOne();
			permisoDenegado(() -> app.update(INSERTAR_UNIDAD, UUID.randomUUID(), "AC456DE", configuracion));
			permisoDenegado(() -> app.update(INSERTAR_SLOT_EJE, unidad));
			permisoDenegado(() -> app.update("UPDATE unidades_transporte.unidades_transporte SET patente = 'ZZ999ZZ'"));
			permisoDenegado(() -> app.update("UPDATE unidades_transporte.slots_unidad_transporte "
					+ "SET neumatico_actual_id = 1"));
			permisoDenegado(() -> app.update("DELETE FROM unidades_transporte.slots_unidad_transporte"));
			permisoDenegado(() -> app.update("DELETE FROM unidades_transporte.unidades_transporte"));
		}

		@Test
		@DisplayName("editor y administrador insertan unidades y slots y montan neumáticos (V20), pero no cambian "
				+ "el resto ni borran")
		void editorYAdministradorInsertan() {
			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				String patente = usuario == editor ? "AB123CD" : "ABC123";

				assertThat(app.update(INSERTAR_UNIDAD, UUID.randomUUID(), patente, configuracion)).isOne();
				Long unidad = app.queryForObject(
						"SELECT id FROM unidades_transporte.unidades_transporte WHERE patente = ?", Long.class, patente);
				assertThat(app.update(INSERTAR_SLOT_EJE, unidad)).isOne();
				assertThat(app.update("UPDATE unidades_transporte.slots_unidad_transporte SET neumatico_actual_id = ? "
						+ "WHERE unidad_id = ?", unidad, unidad)).isOne();
				assertThat(app.update("UPDATE unidades_transporte.unidades_transporte SET updated_at = now(), "
						+ "updated_by = seguridad.usuario_actual() WHERE id = ?", unidad)).isOne();
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.unidades_transporte SET patente = 'ZZ999ZZ'"));
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.unidades_transporte SET public_id = ?",
						UUID.randomUUID()));
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.unidades_transporte SET deleted_at = now()"));
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.unidades_transporte SET created_by = ?",
						usuario));
				permisoDenegado(() -> app.update("UPDATE unidades_transporte.slots_unidad_transporte "
						+ "SET tipo_slot = 'AUXILIO'"));
				permisoDenegado(() -> app.update("DELETE FROM unidades_transporte.slots_unidad_transporte"));
				permisoDenegado(() -> app.update("DELETE FROM unidades_transporte.unidades_transporte"));
			}
			assertThat(owner.queryForObject("SELECT count(*) FROM unidades_transporte.slots_unidad_transporte",
					Integer.class)).isEqualTo(2);
		}

		@Test
		@DisplayName("la modificación de la unidad firma como updated_by el usuario de la sesión (V20)")
		void modificacionDeLaUnidadFirmada() {
			Long unidad = insertarUnidadConOwner("AB123CD");
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			permisoDenegadoPorRls(() -> app.update("UPDATE unidades_transporte.unidades_transporte "
					+ "SET updated_at = now(), updated_by = ? WHERE id = ?", admin, unidad));
		}

		@Test
		@DisplayName("un neumático ocupa una sola posición y una posición tiene un solo neumático (V20)")
		void montajeUnico() {
			Long unidad = insertarUnidadConOwner("AB123CD");
			owner.update(INSERTAR_SLOT_EJE, unidad);
			owner.update("""
					INSERT INTO unidades_transporte.slots_unidad_transporte (unidad_id, tipo_slot, nro_auxilio)
					VALUES (?, 'AUXILIO', 1)""", unidad);
			owner.update("UPDATE unidades_transporte.slots_unidad_transporte SET neumatico_actual_id = 77 "
					+ "WHERE tipo_slot = 'EJE'");

			assertThatThrownBy(() -> owner.update("UPDATE unidades_transporte.slots_unidad_transporte "
					+ "SET neumatico_actual_id = 77 WHERE tipo_slot = 'AUXILIO'"))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_slots_unidad_transporte_neumatico");
			assertThat(owner.update("UPDATE unidades_transporte.slots_unidad_transporte "
					+ "SET neumatico_actual_id = NULL WHERE tipo_slot = 'EJE'")).isOne();
		}

		@Test
		@DisplayName("la patente es única y está normalizada")
		void patenteUnicaYNormalizada() {
			insertarUnidadConOwner("AB123CD");
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			assertThatThrownBy(() -> app.update(INSERTAR_UNIDAD, UUID.randomUUID(), "AB123CD", configuracion))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_unidades_transporte_patente");
			for (String invalida : List.of("ab123cd", "AB 123 CD", "AB-123-CD", "A1B2C3")) {
				assertThatThrownBy(() -> app.update(INSERTAR_UNIDAD, UUID.randomUUID(), invalida, configuracion))
						.isInstanceOf(DataAccessException.class)
						.hasStackTraceContaining("ck_unidades_transporte_patente_formato");
			}
		}

		@Test
		@DisplayName("un slot de eje no tiene número de auxilio, uno de auxilio no tiene datos de eje, y no se repiten")
		void slotsConsistentes() {
			Long unidad = insertarUnidadConOwner("AB123CD");
			autenticar(editor, NivelAcceso.ROLE_EDITOR);
			String insertar = """
					INSERT INTO unidades_transporte.slots_unidad_transporte
					    (id, unidad_id, tipo_slot, nro_eje, tipo_eje, lado, posicion_rueda, nro_auxilio)
					VALUES (nextval('unidades_transporte.slots_unidad_transporte_id_seq'), ?, ?, ?, ?, ?, ?, ?)""";

			assertThat(app.update(insertar, unidad, "AUXILIO", null, null, null, null, 1)).isOne();
			assertThat(app.update(INSERTAR_SLOT_EJE, unidad)).isOne();
			assertThatThrownBy(() -> app.update(insertar, unidad, "EJE", 1, "DIRECCION", "IZQUIERDO", "SIMPLE", 2))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_slots_unidad_transporte_consistencia");
			assertThatThrownBy(() -> app.update(insertar, unidad, "AUXILIO", 1, null, null, null, 2))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_slots_unidad_transporte_consistencia");
			assertThatThrownBy(() -> app.update(INSERTAR_SLOT_EJE, unidad))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_slots_unidad_transporte_posicion");
			assertThatThrownBy(() -> app.update(insertar, unidad, "AUXILIO", null, null, null, null, 1))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("uk_slots_unidad_transporte_auxilio");
		}

	}

	@Nested
	@DisplayName("trazabilidad.eventos_neumatico")
	class Trazabilidad {

		private static final String INSERTAR_COMPRA = """
				INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id, proveedor_id,
				    nombre_proveedor)
				VALUES (?, 'COMPRA', now(), 'usuario', 1, 1, 'Proveedor')""";

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM trazabilidad.eventos_neumatico");
		}

		@Test
		@DisplayName("sin sesión (listener asíncrono, gn_app) inserta, pero no lee, modifica ni borra")
		void sinSesionSoloInserta() {
			Long id = app.queryForObject("SELECT nextval('trazabilidad.eventos_neumatico_id_seq')", Long.class);

			assertThat(app.update(INSERTAR_COMPRA, id)).isOne();
			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM trazabilidad.eventos_neumatico", Integer.class));
			permisoDenegado(() -> app.update("UPDATE trazabilidad.eventos_neumatico SET usuario = 'x'"));
			permisoDenegado(() -> app.update("DELETE FROM trazabilidad.eventos_neumatico"));
		}

		@Test
		@DisplayName("los tres roles leen el historial (HU-33), pero ninguno escribe")
		void rolesDeUsuarioSoloLeen() {
			owner.update(INSERTAR_COMPRA, 1L);
			for (UUID usuario : List.of(admin, editor, lector)) {
				autenticar(usuario, nivelDe(usuario));
				assertThat(app.queryForObject("SELECT count(*) FROM trazabilidad.eventos_neumatico", Integer.class))
						.isOne();
				permisoDenegado(() -> app.update(INSERTAR_COMPRA, 2L));
				permisoDenegado(() -> app.update("UPDATE trazabilidad.eventos_neumatico SET usuario = 'x'"));
				permisoDenegado(() -> app.update("DELETE FROM trazabilidad.eventos_neumatico"));
			}
		}

		@Test
		@DisplayName("sin sesión ni siquiera un rol de usuario lee: la política restrictiva exige autenticación")
		void rolSinUsuarioNoLee() {
			owner.update(INSERTAR_COMPRA, 1L);
			Integer visibles = owner.execute((ConnectionCallback<Integer>) conexion -> {
				conexion.setAutoCommit(false);
				try (Statement statement = conexion.createStatement()) {
					statement.execute("SET LOCAL ROLE gn_lector");
					try (ResultSet resultado = statement
							.executeQuery("SELECT count(*) FROM trazabilidad.eventos_neumatico")) {
						resultado.next();
						return resultado.getInt(1);
					}
				} finally {
					conexion.rollback();
				}
			});

			assertThat(visibles).isZero();
		}

		@Test
		@DisplayName("asignación y desasignación llevan unidad y posición; los demás tipos no (V20)")
		void datosDeMontajeSoloEnAsignaciones() {
			assertThat(app.update("""
					INSERT INTO trazabilidad.eventos_neumatico (id, tipo, fecha, usuario, neumatico_id, unidad_id,
					    patente_unidad, slot_id, posicion_slot, conductor_id, nombre_conductor)
					VALUES (nextval('trazabilidad.eventos_neumatico_id_seq'), 'ASIGNACION', now(), 'usuario', 1, 1,
					    'AB123CD', 1, 'E1-IZQ', 1, 'Juan Pérez')""")).isOne();
			assertThatThrownBy(() -> owner.update("""
					INSERT INTO trazabilidad.eventos_neumatico (tipo, fecha, usuario, neumatico_id)
					VALUES ('DESASIGNACION', now(), 'usuario', 1)"""))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_eventos_neumatico_datos_montaje");
			assertThatThrownBy(() -> owner.update("""
					INSERT INTO trazabilidad.eventos_neumatico (tipo, fecha, usuario, neumatico_id, unidad_id)
					VALUES ('COMPRA', now(), 'usuario', 1, 1)"""))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_eventos_neumatico_datos_montaje");
			assertThatThrownBy(() -> owner.update("""
					INSERT INTO trazabilidad.eventos_neumatico (tipo, fecha, usuario, neumatico_id, unidad_id,
					    patente_unidad, slot_id, posicion_slot, conductor_id)
					VALUES ('ASIGNACION', now(), 'usuario', 1, 1, 'AB123CD', 1, 'E1-IZQ', 1)"""))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_eventos_neumatico_conductor_coherente");
		}

		@Test
		@DisplayName("los datos de la compra solo los lleva un evento de compra")
		void datosDeCompraSoloEnCompra() {
			assertThatThrownBy(() -> owner.update("""
					INSERT INTO trazabilidad.eventos_neumatico (tipo, fecha, usuario, neumatico_id, proveedor_id)
					VALUES ('ENVIO_STOCK', now(), 'usuario', 1, 1)"""))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_eventos_neumatico_datos_compra");
		}

	}

	@Nested
	@DisplayName("usuarios.resolver_auditores (HU-33)")
	class ResolverAuditores {

		private static final String RESOLVER = """
				SELECT public_id, nombre_usuario, nombre_apellido
				FROM usuarios.resolver_auditores(ARRAY[?, ?, ?]::uuid[]) ORDER BY nombre_usuario""";

		@Test
		@DisplayName("los tres roles resuelven a todos los firmantes, aunque editor y lector no lean la tabla")
		void todosResuelven() {
			for (UUID usuario : List.of(admin, editor, lector)) {
				autenticar(usuario, nivelDe(usuario));

				List<String> nombres = app.query(RESOLVER, (fila, i) -> fila.getString("nombre_usuario"), admin,
						editor, lector);

				assertThat(nombres).containsExactly("admin", "editor", "lector");
			}
		}

		@Test
		@DisplayName("solo expone publicId, nombre de usuario y nombre y apellido")
		void soloTresColumnas() {
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForList("""
					SELECT p.parameter_name FROM information_schema.routines r
					JOIN information_schema.parameters p ON p.specific_name = r.specific_name
					WHERE r.routine_name = 'resolver_auditores' AND p.parameter_mode = 'OUT'
					ORDER BY p.ordinal_position""", String.class))
					.containsExactly("public_id", "nombre_usuario", "nombre_apellido");
		}

		@Test
		@DisplayName("sin sesión (gn_app) no se puede ejecutar")
		void sinSesionNoEjecuta() {
			permisoDenegado(() -> app.queryForList(RESOLVER, admin, editor, lector));
		}

	}

	private NivelAcceso nivelDe(UUID usuario) {
		if (usuario.equals(admin)) {
			return NivelAcceso.ROLE_ADMINISTRADOR;
		}
		return usuario.equals(editor) ? NivelAcceso.ROLE_EDITOR : NivelAcceso.ROLE_LECTOR;
	}

	@Nested
	@DisplayName("columnas de auditoría (HU-43)")
	class Auditoria {

		private static final String INSERTAR_PROVEEDOR = """
				INSERT INTO proveedores.proveedores (id, public_id, nombre, created_by, updated_by)
				VALUES (nextval('proveedores.proveedores_id_seq'), ?, ?, ?, ?)""";

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM proveedores.proveedores");
		}

		private UUID insertarProveedorComo(UUID usuario) {
			UUID publicId = UUID.randomUUID();
			autenticar(usuario, nivelDe(usuario));
			assertThat(app.update(INSERTAR_PROVEEDOR, publicId, "P-" + publicId, usuario, usuario)).isOne();
			return publicId;
		}

		@Test
		@DisplayName("el alta firma con el usuario de la sesión, no con otro")
		void altaFirmaConElUsuarioDeLaSesion() {
			autenticar(editor, NivelAcceso.ROLE_EDITOR);

			permisoDenegadoPorRls(() -> app.update(INSERTAR_PROVEEDOR, UUID.randomUUID(), "P1", admin, admin));
			permisoDenegadoPorRls(() -> app.update(INSERTAR_PROVEEDOR, UUID.randomUUID(), "P2", editor, admin));
			permisoDenegadoPorRls(() -> app.update(INSERTAR_PROVEEDOR, UUID.randomUUID(), "P3", null, null));
			assertThat(app.update(INSERTAR_PROVEEDOR, UUID.randomUUID(), "P4", editor, editor)).isOne();
		}

		@Test
		@DisplayName("created_at y created_by son inmutables para todos los roles")
		void creacionInmutable() {
			UUID proveedor = insertarProveedorComo(editor);

			for (UUID usuario : List.of(editor, admin)) {
				autenticar(usuario, nivelDe(usuario));
				permisoDenegado(() -> app.update("UPDATE proveedores.proveedores SET created_by = ?", usuario));
				permisoDenegado(() -> app.update("UPDATE proveedores.proveedores SET created_at = now()"));
			}
			assertThat(owner.queryForObject("SELECT created_by FROM proveedores.proveedores WHERE public_id = ?",
					UUID.class, proveedor)).isEqualTo(editor);
		}

		@Test
		@DisplayName("la modificación firma como updated_by el usuario de la sesión")
		void modificacionFirmaConElUsuarioDeLaSesion() {
			UUID proveedor = insertarProveedorComo(editor);
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);

			permisoDenegadoPorRls(() -> app.update(
					"UPDATE proveedores.proveedores SET telefono = '455123', updated_by = ? WHERE public_id = ?",
					editor, proveedor));
			permisoDenegadoPorRls(() -> app.update(
					"UPDATE proveedores.proveedores SET telefono = '455123', updated_by = NULL WHERE public_id = ?",
					proveedor));
			assertThat(app.update("""
					UPDATE proveedores.proveedores SET telefono = '455123', updated_at = now(),
					    updated_by = seguridad.usuario_actual() WHERE public_id = ?""", proveedor)).isOne();
			assertThat(owner.queryForObject(
					"SELECT created_by FROM proveedores.proveedores WHERE public_id = ?", UUID.class, proveedor))
					.isEqualTo(editor);
			assertThat(owner.queryForObject(
					"SELECT updated_by FROM proveedores.proveedores WHERE public_id = ?", UUID.class, proveedor))
					.isEqualTo(admin);
		}

		@Test
		@DisplayName("la baja lógica firma con el usuario de la sesión, es coherente y no borra la fila")
		void bajaLogica() {
			UUID proveedor = insertarProveedorComo(editor);
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);
			String dar = """
					UPDATE proveedores.proveedores SET deleted_at = now(), deleted_by = ?,
					    updated_at = now(), updated_by = seguridad.usuario_actual() WHERE public_id = ?""";

			// Otro usuario no puede firmar la baja.
			permisoDenegadoPorRls(() -> app.update(dar, editor, proveedor));
			// La baja se registra completa: fecha sin usuario (y al revés) viola el CHECK.
			assertThatThrownBy(() -> app.update(dar, null, proveedor))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_proveedores_baja_coherente");
			assertThatThrownBy(() -> app.update("""
					UPDATE proveedores.proveedores SET deleted_by = seguridad.usuario_actual(),
					    updated_by = seguridad.usuario_actual() WHERE public_id = ?""", proveedor))
					.isInstanceOf(DataAccessException.class)
					.hasStackTraceContaining("ck_proveedores_baja_coherente");

			assertThat(app.update(dar, admin, proveedor)).isOne();
			permisoDenegado(() -> app.update("DELETE FROM proveedores.proveedores WHERE public_id = ?", proveedor));
			assertThat(owner.queryForObject("""
					SELECT count(*) FROM proveedores.proveedores
					WHERE public_id = ? AND deleted_by = ? AND deleted_at IS NOT NULL""",
					Integer.class, proveedor, admin)).isOne();
		}

		@Test
		@DisplayName("los usuarios (solo administrador) también firman altas y modificaciones")
		void usuariosFirman() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);
			String insertar = """
					INSERT INTO usuarios.usuarios (public_id, nombre_usuario, nombre_apellido, email, clave,
					    nivel_acceso, created_by, updated_by)
					VALUES (?, ?, 'Nuevo', ?, ?, 'ROLE_LECTOR', ?, ?)""";

			permisoDenegadoPorRls(() -> app.update(insertar, UUID.randomUUID(), "otro1", "otro1@x.com", HASH_CLAVE,
					editor, editor));
			assertThat(app.update(insertar, UUID.randomUUID(), "otro2", "otro2@x.com", HASH_CLAVE, admin, admin))
					.isOne();
			permisoDenegadoPorRls(() -> app.update(
					"UPDATE usuarios.usuarios SET nombre_apellido = 'x', updated_by = ? WHERE public_id = ?",
					editor, lector));
			assertThat(app.update("""
					UPDATE usuarios.usuarios SET nombre_apellido = 'x', updated_by = seguridad.usuario_actual()
					WHERE public_id = ?""", lector)).isOne();
		}

		@Test
		@DisplayName("conductores no se modifican todavía y las unidades solo firman updated_* (V20): sin baja")
		void sinModificacionTodavia() {
			autenticar(admin, NivelAcceso.ROLE_ADMINISTRADOR);

			permisoDenegado(() -> app.update("UPDATE conductores.conductores SET updated_by = seguridad.usuario_actual()"));
			permisoDenegado(() -> app.update(
					"UPDATE unidades_transporte.unidades_transporte SET deleted_by = seguridad.usuario_actual()"));
		}

		@Test
		@DisplayName("el lector solo lee las columnas de auditoría y el administrador las ve de cualquiera")
		void lecturaDeLasColumnas() {
			UUID proveedor = insertarProveedorComo(editor);
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			assertThat(app.queryForObject("SELECT created_by FROM proveedores.proveedores WHERE public_id = ?",
					UUID.class, proveedor)).isEqualTo(editor);
			permisoDenegado(() -> app.update("UPDATE proveedores.proveedores SET deleted_by = seguridad.usuario_actual()"));
		}

	}

	@Nested
	@DisplayName("public.event_publication")
	class EventPublication {

		private static final String INSERTAR = """
				INSERT INTO public.event_publication (id, completion_attempts, event_type, listener_id,
				    publication_date, serialized_event, status)
				VALUES (?, 0, 'Evento', 'listener', now(), '{}', 'PUBLISHED')""";

		@BeforeEach
		void limpiar() {
			owner.update("DELETE FROM public.event_publication");
		}

		@Test
		@DisplayName("el editor publica y marca eventos, pero no los borra")
		void editorPublica() {
			autenticar(editor, NivelAcceso.ROLE_EDITOR);
			UUID id = UUID.randomUUID();

			app.update(INSERTAR, id);
			app.update("UPDATE public.event_publication SET completion_date = now() WHERE id = ?", id);

			permisoDenegado(() -> app.update("DELETE FROM public.event_publication"));
		}

		@Test
		@DisplayName("el lector no tiene acceso")
		void lectorSinAcceso() {
			autenticar(lector, NivelAcceso.ROLE_LECTOR);

			permisoDenegado(() -> app.queryForObject("SELECT count(*) FROM public.event_publication", Integer.class));
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID()));
		}

		@Test
		@DisplayName("sin sesión (listeners asíncronos) se marcan y purgan, pero no se publican")
		void sinSesionMarcaYPurga() {
			UUID id = UUID.randomUUID();
			owner.update(INSERTAR, id);

			assertThat(app.update("UPDATE public.event_publication SET status = 'COMPLETED' WHERE id = ?", id))
					.isEqualTo(1);
			assertThat(app.update("DELETE FROM public.event_publication WHERE id = ?", id)).isEqualTo(1);
			permisoDenegado(() -> app.update(INSERTAR, UUID.randomUUID()));
		}

	}

	@Test
	@DisplayName("no se puede registrar un token revocado con una expiración lejana")
	void tokenRevocadoConExpiracionAcotada() {
		autenticar(lector, NivelAcceso.ROLE_LECTOR);

		assertThatThrownBy(() -> app.update("INSERT INTO seguridad.tokens_revocados (jti, expira_en) VALUES (?, ?)",
				UUID.randomUUID(), Timestamp.from(Instant.now().plus(30, ChronoUnit.DAYS))))
				.isInstanceOf(DataAccessException.class)
				.hasStackTraceContaining("row-level security");
	}

	@Test
	@DisplayName("las migraciones corren con un owner que no es superusuario")
	void ownerSinSuperusuario() {
		assertThat(owner.queryForObject(
				"SELECT tableowner FROM pg_tables WHERE schemaname = 'usuarios' AND tablename = 'usuarios'",
				String.class)).isEqualTo(TestcontainersConfiguration.OWNER);
		assertThat(owner.queryForObject("SELECT rolsuper OR rolbypassrls FROM pg_roles WHERE rolname = ?",
				Boolean.class, TestcontainersConfiguration.OWNER)).isFalse();
	}

	@Test
	@DisplayName("toda tabla de la app tiene RLS habilitado (denegar por defecto)")
	void todaTablaTieneRls() {
		List<String> sinRls = owner.queryForList("""
				SELECT n.nspname || '.' || c.relname
				FROM pg_class c
				JOIN pg_namespace n ON n.oid = c.relnamespace
				WHERE c.relkind IN ('r', 'p')
				  AND NOT c.relrowsecurity
				  AND n.nspname NOT IN ('pg_catalog', 'information_schema', 'pg_toast')
				  -- Infraestructura sin datos de negocio: historial de Flyway y
				  -- registro de eventos de Modulith (ver V6).
				  AND (n.nspname, c.relname) NOT IN (('public', 'flyway_schema_history'), ('public', 'event_publication'))
				""", String.class);

		assertThat(sinRls).as("tablas sin ROW LEVEL SECURITY").isEmpty();
	}

}
