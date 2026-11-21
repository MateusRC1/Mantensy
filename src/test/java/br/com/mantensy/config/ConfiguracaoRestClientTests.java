package br.com.mantensy.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestClient;

import br.com.mantensy.service.TelegramBotApiClient;
import br.com.mantensy.service.TelegramClient;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class ConfiguracaoRestClientTests {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner();

	@Test
	void deveDisponibilizarBuilderQuandoNaoExistirOutroBean() {
		contextRunner
				.withUserConfiguration(ConfiguracaoRestClient.class)
				.run(contexto -> assertThat(contexto).hasSingleBean(RestClient.Builder.class));
	}

	@Test
	void naoDeveCriarBuilderDuplicadoQuandoAplicacaoJaFornecerUm() {
		contextRunner
				.withUserConfiguration(
						ConfiguracaoRestClientPersonalizado.class,
						ConfiguracaoRestClient.class)
				.run(contexto -> {
					assertThat(contexto).hasSingleBean(RestClient.Builder.class);
					assertThat(contexto).hasBean("restClientBuilderPersonalizado");
					assertThat(contexto).doesNotHaveBean("restClientBuilder");
				});
	}

	@Test
	void deveInicializarClienteTelegramComBuilderConfigurado() {
		contextRunner
				.withUserConfiguration(ConfiguracaoClienteTelegram.class)
				.withPropertyValues(
						"mantensy.telegram.enabled=true",
						"mantensy.telegram.bot-token=token-exclusivo-de-teste",
						"mantensy.telegram.api-base-url=http://telegram.fake")
				.run(contexto -> {
					assertThat(contexto).hasNotFailed();
					assertThat(contexto).hasSingleBean(RestClient.Builder.class);
					assertThat(contexto).hasSingleBean(TelegramClient.class);
				});
	}

	@Configuration(proxyBeanMethods = false)
	static class ConfiguracaoRestClientPersonalizado {

		@Bean
		RestClient.Builder restClientBuilderPersonalizado() {
			return RestClient.builder();
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import({ConfiguracaoRestClient.class, TelegramBotApiClient.class})
	static class ConfiguracaoClienteTelegram {

		@Bean
		ObjectMapper objectMapper() {
			return new JsonMapper();
		}
	}
}
