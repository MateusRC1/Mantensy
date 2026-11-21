package br.com.mantensy.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MigracaoConsolidacaoTests {

	private final String url = ambiente("MANTENSY_TEST_DB_URL", "jdbc:postgresql://localhost:5432/mantensy_test");
	private final String usuario = ambiente("MANTENSY_TEST_DB_USERNAME", "mantensy");
	private final String senha = ambiente("MANTENSY_TEST_DB_PASSWORD", "mantensy");
	private String schema;

	@BeforeEach
	void criarSchemaIsolado() throws SQLException {
		schema = "migracao_" + UUID.randomUUID().toString().replace("-", "");
		executar("CREATE SCHEMA " + schema);
	}

	@AfterEach
	void removerSchemaIsolado() throws SQLException {
		if (schema != null) {
			executar("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
		}
	}

	@Test
	void instalaEstruturaCompletaEmBancoNovoSemDependerDeHibernate() throws SQLException {
		flyway().migrate();
		inserirUsuario();
		inserirNotificacaoCancelada(1L, "cancelada-instalacao-nova");

		assertTrue(existeTabela("usuario"));
		assertTrue(existeColuna("usuario", "telegram_chat_id"));
		assertTrue(existeTabela("token_usuario"));
		assertTrue(existeTabela("estado_polling_telegram"));
		assertTrue(existeColuna("veiculo", "foto_arquivo"));
		assertEquals("YES", valorTexto("SELECT is_nullable FROM information_schema.columns "
				+ "WHERE table_schema = '" + schema + "' AND table_name = 'veiculo' "
				+ "AND column_name = 'foto_arquivo'"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM pg_constraint "
				+ "WHERE conrelid = 'veiculo'::regclass AND conname = 'uk_veiculo_foto_arquivo' "
				+ "AND contype = 'u'"));
		executarNoSchema("INSERT INTO veiculo (marca, modelo, placa, quilometragem_atual, foto_arquivo) "
				+ "VALUES ('Marca', 'Modelo', 'FOT0001', 0, '00000000-0000-0000-0000-000000000001.jpg')");
		assertThrows(SQLException.class, () -> executarNoSchema(
				"INSERT INTO veiculo (marca, modelo, placa, quilometragem_atual, foto_arquivo) "
						+ "VALUES ('Outra', 'Outro', 'FOT0002', 0, "
						+ "'00000000-0000-0000-0000-000000000001.jpg')"));
		assertFalse(existeTabela("integracao_telegram"));
		assertFalse(existeTabela("token_confirmacao_email"));
		assertFalse(existeTabela("token_vinculo_telegram"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM notificacao WHERE status = 'CANCELADA'"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM flyway_schema_history "
				+ "WHERE version = '1.1' AND success"));
		assertEquals("4", valorTexto("SELECT MAX(version) FROM flyway_schema_history WHERE success"));
	}

	@Test
	void baselineDeSchemaLegadoRealPreservaDadosConsolidadosAoExecutarV3() throws SQLException {
		flywayAteVersaoUm().migrate();
		reproduzirNomesEStatusDoSchemaLegado();
		inserirFixtureLegadoReal();
		executarNoSchema("DROP TABLE flyway_schema_history");

		flywayComBaselineAteVersaoDois().migrate();

		assertEquals("998877", valorTexto("SELECT telegram_chat_id FROM usuario WHERE id = 42"));
		assertEquals("2026-11-20 10:00:00", valorTexto(
				"SELECT telegram_data_vinculo FROM usuario WHERE id = 42"));
		assertEquals("6", valorTexto("SELECT COUNT(*) FROM token_usuario"));
		assertEquals("4", valorTexto("SELECT COUNT(*) FROM token_usuario "
				+ "WHERE finalidade = 'CONFIRMACAO_CADASTRO' AND email_destino IS NULL"));
		assertEquals("2", valorTexto("SELECT COUNT(*) FROM token_usuario "
				+ "WHERE finalidade = 'CONFIRMACAO_CADASTRO' AND data_utilizacao IS NOT NULL"));
		assertEquals("2", valorTexto("SELECT COUNT(*) FROM token_usuario "
				+ "WHERE finalidade = 'CONFIRMACAO_CADASTRO' AND data_revogacao IS NOT NULL"));
		assertEquals("4", valorTexto("SELECT COUNT(*) FROM token_usuario novo "
				+ "JOIN token_confirmacao_email legado ON legado.token_hash = novo.token_hash "
				+ "WHERE novo.email_destino IS NULL"));
		assertEquals("2", valorTexto("SELECT COUNT(*) FROM token_usuario novo "
				+ "JOIN token_vinculo_telegram legado ON legado.token_hash = novo.token_hash "
				+ "WHERE novo.finalidade = 'VINCULO_TELEGRAM' AND novo.email_destino IS NULL"));
		assertEquals("2026-11-19 22:43:14.303241", valorTexto("SELECT data_utilizacao "
				+ "FROM token_usuario WHERE token_hash = repeat('a', 64)"));
		assertEquals("2026-11-20 01:18:37.239633", valorTexto("SELECT data_revogacao "
				+ "FROM token_usuario WHERE token_hash = repeat('b', 64)"));
		assertThrows(SQLException.class, () -> executarNoSchema("""
				INSERT INTO token_usuario (
				    usuario_id, token_hash, finalidade, email_destino, data_criacao, data_expiracao
				) VALUES (
				    42, repeat('0', 64), 'CONFIRMACAO_CADASTRO', NULL,
				    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '1 day'
				)
				"""));
		assertTrue(Long.parseLong(valorTexto("""
				INSERT INTO token_usuario (
				    usuario_id, token_hash, finalidade, data_criacao, data_expiracao
				) VALUES (
				    42, repeat('1', 64), 'VINCULO_TELEGRAM', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '10 minutes'
				) RETURNING id
				""")) >= 7L);
		inserirNotificacaoCancelada(42L, "cancelada-schema-legado");
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM notificacao WHERE status = 'CANCELADA'"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM pg_constraint "
				+ "WHERE conrelid = 'notificacao'::regclass AND conname = 'ck_notificacao_status'"));
		assertEquals("0", valorTexto("SELECT COUNT(*) FROM pg_constraint "
				+ "WHERE conrelid = 'notificacao'::regclass AND conname = 'notificacao_status_check'"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM pg_constraint "
				+ "WHERE conrelid = 'notificacao'::regclass AND conname = 'notificacao_canal_check'"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM pg_constraint "
				+ "WHERE conrelid = 'notificacao'::regclass AND conname = 'notificacao_evento_check'"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM flyway_schema_history "
				+ "WHERE version = '1.1' AND success"));

		flyway().migrate();

		assertFalse(existeTabela("integracao_telegram"));
		assertFalse(existeTabela("token_confirmacao_email"));
		assertFalse(existeTabela("token_vinculo_telegram"));
		assertEquals("7", valorTexto("SELECT COUNT(*) FROM token_usuario"));
		assertEquals("998877", valorTexto("SELECT telegram_chat_id FROM usuario WHERE id = 42"));
		assertEquals("2026-11-20 10:00:00", valorTexto(
				"SELECT telegram_data_vinculo FROM usuario WHERE id = 42"));
		assertEquals("456789", valorTexto(
				"SELECT ultimo_update_id FROM estado_polling_telegram WHERE id = 1"));
		assertTrue(existeTabela("notificacao"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM notificacao "
				+ "WHERE chave_idempotencia = 'cancelada-schema-legado' AND status = 'CANCELADA'"));
		assertTrue(existeTabela("autorizacao_oficina"));
		assertEquals("autorizacao-legado", valorTexto("SELECT codigo_identificador "
				+ "FROM autorizacao_oficina WHERE id = 1"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM flyway_schema_history "
				+ "WHERE version = '3' AND success"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM flyway_schema_history "
				+ "WHERE version = '4' AND success"));
		assertTrue(existeColuna("veiculo", "foto_arquivo"));
	}

	@Test
	void falhaExplicitaReverteTodaMigracaoQuandoHashesColidem() throws SQLException {
		flywayAteVersaoUm().migrate();
		inserirUsuario();
		executarNoSchema("""
				INSERT INTO token_confirmacao_email (
				    usuario_id, token_hash, finalidade, email_destino, data_criacao, data_expiracao
				) VALUES (
				    1, repeat('d', 64), 'CADASTRO', 'proprietario@mantensy.com',
				    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '1 day'
				)
				""");
		executarNoSchema("""
				INSERT INTO token_vinculo_telegram (
				    usuario_id, token_hash, data_criacao, data_expiracao
				) VALUES (
				    1, repeat('d', 64), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '10 minutes'
				)
				""");

		assertThrows(FlywayException.class, () -> flyway().migrate());

		assertFalse(existeTabela("token_usuario"));
		assertFalse(existeColuna("usuario", "telegram_chat_id"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM token_confirmacao_email"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM token_vinculo_telegram"));
	}

	@Test
	void falhaExplicitaQuandoTokenEmailAtivoNaoPossuiDestino() throws SQLException {
		flywayAteVersaoUm().migrate();
		inserirUsuario();
		executarNoSchema("""
				INSERT INTO token_confirmacao_email (
				    usuario_id, token_hash, finalidade, email_destino, data_criacao, data_expiracao
				) VALUES (
				    1, repeat('9', 64), 'CADASTRO', NULL,
				    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '1 day'
				)
				""");

		assertThrows(FlywayException.class, () -> flyway().migrate());

		assertFalse(existeTabela("token_usuario"));
		assertFalse(existeColuna("usuario", "telegram_chat_id"));
		assertEquals("1", valorTexto("SELECT COUNT(*) FROM token_confirmacao_email "
				+ "WHERE email_destino IS NULL AND data_utilizacao IS NULL AND data_revogacao IS NULL"));
	}

	private void reproduzirNomesEStatusDoSchemaLegado() throws SQLException {
		executarNoSchema("ALTER TABLE notificacao "
				+ "RENAME CONSTRAINT ck_notificacao_canal TO notificacao_canal_check");
		executarNoSchema("ALTER TABLE notificacao "
				+ "RENAME CONSTRAINT ck_notificacao_evento TO notificacao_evento_check");
		executarNoSchema("ALTER TABLE notificacao DROP CONSTRAINT ck_notificacao_status");
		executarNoSchema("""
				ALTER TABLE notificacao
				ADD CONSTRAINT notificacao_status_check CHECK (
				    status IN ('PENDENTE', 'PROCESSANDO', 'ENVIADA', 'FALHA')
				)
				""");
		executarNoSchema("ALTER TABLE usuario "
				+ "RENAME CONSTRAINT ck_usuario_tipo TO usuario_tipo_usuario_check");
		executarNoSchema("ALTER TABLE token_confirmacao_email "
				+ "RENAME CONSTRAINT uk_token_confirmacao_email_hash TO ukqh7sfeyvn4w3l895jo9bx1one");
	}

	private void inserirFixtureLegadoReal() throws SQLException {
		executarNoSchema("""
				INSERT INTO usuario (id, ativo, email, nome, senha_hash, tipo_usuario, email_verificado)
				VALUES
				    (42, TRUE, 'usuario42@mantensy.local', 'Usuário 42', 'hash', 'PROPRIETARIO', TRUE),
				    (43, TRUE, 'usuario43@mantensy.local', 'Usuário 43', 'hash', 'PROPRIETARIO', TRUE)
				""");
		executarNoSchema("""
				INSERT INTO integracao_telegram (
				    usuario_id, ativo, chat_id, data_vinculo, data_desvinculo
				) VALUES (42, TRUE, '998877', TIMESTAMP '2026-11-20 10:00:00', NULL)
				""");
		executarNoSchema("""
				INSERT INTO token_confirmacao_email (
				    id, usuario_id, token_hash, finalidade, email_destino,
				    data_criacao, data_expiracao, data_utilizacao, data_revogacao
				) VALUES
				(
				    1, 42, repeat('a', 64), 'CADASTRO', NULL,
				    TIMESTAMP '2026-11-19 22:41:58.912740', TIMESTAMP '2026-11-20 22:41:58.912740',
				    TIMESTAMP '2026-11-19 22:43:14.303241', NULL
				),
				(
				    2, 43, repeat('b', 64), 'CADASTRO', NULL,
				    TIMESTAMP '2026-11-19 22:50:32.258855', TIMESTAMP '2026-11-20 22:50:32.258855',
				    NULL, TIMESTAMP '2026-11-20 01:18:37.239633'
				),
				(
				    3, 43, repeat('c', 64), 'CADASTRO', NULL,
				    TIMESTAMP '2026-11-19 22:51:32.357262', TIMESTAMP '2026-11-20 22:51:32.357262',
				    NULL, TIMESTAMP '2026-11-20 01:18:37.239633'
				),
				(
				    4, 43, repeat('d', 64), 'CADASTRO', NULL,
				    TIMESTAMP '2026-11-19 22:56:32.562138', TIMESTAMP '2026-11-20 22:56:32.562138',
				    TIMESTAMP '2026-11-20 01:18:37.239633', NULL
				)
				""");
		executarNoSchema("""
				INSERT INTO token_vinculo_telegram (
				    usuario_id, token_hash, data_criacao, data_expiracao, data_utilizacao, data_revogacao
				) VALUES
				    (42, repeat('e', 64), TIMESTAMP '2026-11-20 11:00:00',
				        TIMESTAMP '2026-11-20 11:10:00', TIMESTAMP '2026-11-20 11:05:00', NULL),
				    (43, repeat('f', 64), TIMESTAMP '2026-11-20 12:00:00',
				        TIMESTAMP '2026-11-20 12:10:00', NULL, TIMESTAMP '2026-11-20 12:05:00')
				""");
		executarNoSchema("""
				INSERT INTO estado_polling_telegram (id, ultimo_update_id)
				VALUES (1, 456789)
				""");
		executarNoSchema("""
				INSERT INTO veiculo (id, marca, modelo, placa, quilometragem_atual)
				VALUES (1, 'Marca', 'Modelo', 'ABC1D23', 72500)
				""");
		executarNoSchema("""
				INSERT INTO autorizacao_oficina (
				    id, codigo_hash, codigo_identificador, data_criacao, data_expiracao,
				    proprietario_gerador_id, veiculo_id
				) VALUES (
				    1, 'hash-autorizacao', 'autorizacao-legado',
				    TIMESTAMP '2026-11-20 09:00:00', TIMESTAMP '2026-11-20 09:30:00', 42, 1
				)
				""");
	}

	private void inserirUsuario() throws SQLException {
		executarNoSchema("""
				INSERT INTO usuario (id, ativo, email, nome, senha_hash, tipo_usuario, email_verificado)
				VALUES (1, TRUE, 'proprietario@mantensy.com', 'Proprietário', 'hash', 'PROPRIETARIO', TRUE)
				""");
	}

	private void inserirNotificacaoCancelada(Long usuarioId, String chave) throws SQLException {
		executarNoSchema("""
				INSERT INTO notificacao (
				    canal, chave_idempotencia, data_criacao, evento, status, tentativas,
				    usuario_destinatario_id
				) VALUES (
				    'EMAIL', '%s', CURRENT_TIMESTAMP, 'CONFIRMACAO_CADASTRO', 'CANCELADA', 0, %d
				)
				""".formatted(chave, usuarioId));
	}

	private Flyway flyway() {
		return Flyway.configure()
				.dataSource(url, usuario, senha)
				.schemas(schema)
				.defaultSchema(schema)
				.locations("classpath:db/migration")
				.load();
	}

	private Flyway flywayAteVersaoUm() {
		return Flyway.configure()
				.dataSource(url, usuario, senha)
				.schemas(schema)
				.defaultSchema(schema)
				.locations("classpath:db/migration")
				.target("1")
				.load();
	}

	private Flyway flywayComBaselineAteVersaoDois() {
		return Flyway.configure()
				.dataSource(url, usuario, senha)
				.schemas(schema)
				.defaultSchema(schema)
				.locations("classpath:db/migration")
				.baselineOnMigrate(true)
				.baselineVersion("1")
				.target("2")
				.load();
	}

	private void executar(String sql) throws SQLException {
		try (Connection conexao = DriverManager.getConnection(url, usuario, senha);
				Statement comando = conexao.createStatement()) {
			comando.execute(sql);
		}
	}

	private void executarNoSchema(String sql) throws SQLException {
		try (Connection conexao = DriverManager.getConnection(url, usuario, senha);
				Statement comando = conexao.createStatement()) {
			comando.execute("SET search_path TO " + schema);
			comando.execute(sql);
		}
	}

	private String valorTexto(String sql) throws SQLException {
		try (Connection conexao = DriverManager.getConnection(url, usuario, senha);
				Statement comando = conexao.createStatement()) {
			comando.execute("SET search_path TO " + schema);
			try (ResultSet resultado = comando.executeQuery(sql)) {
				resultado.next();
				return resultado.getString(1);
			}
		}
	}

	private boolean existeTabela(String tabela) throws SQLException {
		return "1".equals(valorTexto("SELECT COUNT(*) FROM information_schema.tables "
				+ "WHERE table_schema = '" + schema + "' AND table_name = '" + tabela + "'"));
	}

	private boolean existeColuna(String tabela, String coluna) throws SQLException {
		return "1".equals(valorTexto("SELECT COUNT(*) FROM information_schema.columns "
				+ "WHERE table_schema = '" + schema + "' AND table_name = '" + tabela + "' "
				+ "AND column_name = '" + coluna + "'"));
	}

	private String ambiente(String nome, String padrao) {
		String valor = System.getenv(nome);
		return valor == null || valor.isBlank() ? padrao : valor;
	}
}
