package br.com.mantensy.migration;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = {
		"spring.flyway.enabled=true",
		"spring.jpa.hibernate.ddl-auto=validate",
		"mantensy.telegram.enabled=false",
		"mantensy.notificacoes.worker.habilitado=false",
		"mantensy.mail.enabled=false"
})
class FlywayHibernateValidacaoTests {

	private static final String URL_BASE = ambiente(
			"MANTENSY_TEST_DB_URL", "jdbc:postgresql://localhost:5432/mantensy_test");
	private static final String USUARIO = ambiente("MANTENSY_TEST_DB_USERNAME", "mantensy");
	private static final String SENHA = ambiente("MANTENSY_TEST_DB_PASSWORD", "mantensy");
	private static final String SCHEMA = "validacao_" + UUID.randomUUID().toString().replace("-", "");

	static {
		try {
			executar("CREATE SCHEMA " + SCHEMA);
		}
		catch (SQLException exception) {
			throw new ExceptionInInitializerError(exception);
		}
	}

	@DynamicPropertySource
	static void configurarBanco(DynamicPropertyRegistry registry) {
		String separador = URL_BASE.contains("?") ? "&" : "?";
		registry.add("spring.datasource.url", () -> URL_BASE + separador + "currentSchema=" + SCHEMA);
		registry.add("spring.datasource.username", () -> USUARIO);
		registry.add("spring.datasource.password", () -> SENHA);
		registry.add("spring.flyway.schemas", () -> SCHEMA);
		registry.add("spring.flyway.default-schema", () -> SCHEMA);
	}

	@AfterAll
	static void removerSchema() throws SQLException {
		executar("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
	}

	@Test
	void contextoInicializaComFlywayEHibernateValidate() {
		// A inicialização do contexto é a própria verificação.
	}

	private static void executar(String sql) throws SQLException {
		try (Connection conexao = DriverManager.getConnection(URL_BASE, USUARIO, SENHA);
				Statement comando = conexao.createStatement()) {
			comando.execute(sql);
		}
	}

	private static String ambiente(String nome, String padrao) {
		String valor = System.getenv(nome);
		return valor == null || valor.isBlank() ? padrao : valor;
	}
}
