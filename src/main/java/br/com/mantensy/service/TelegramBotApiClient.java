package br.com.mantensy.service;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.ObjectMapper;

import br.com.mantensy.exception.FalhaTelegramException;
import br.com.mantensy.exception.FalhaTelegramException.Tipo;

@Component
@ConditionalOnProperty(prefix = "mantensy.telegram", name = "enabled", havingValue = "true")
public class TelegramBotApiClient implements TelegramClient {

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final String caminhoBot;

	public TelegramBotApiClient(
			RestClient.Builder restClientBuilder,
			ObjectMapper objectMapper,
			@Value("${mantensy.telegram.api-base-url:https://api.telegram.org}") String apiBaseUrl,
			@Value("${mantensy.telegram.bot-token:}") String botToken) {
		if (botToken == null || botToken.isBlank()) {
			throw new IllegalStateException("MANTENSY_TELEGRAM_BOT_TOKEN é obrigatório quando Telegram está habilitado.");
		}
		this.restClient = restClientBuilder.baseUrl(removerBarraFinal(apiBaseUrl)).build();
		this.objectMapper = objectMapper;
		this.caminhoBot = "/bot" + botToken;
	}

	@Override
	public List<TelegramUpdate> buscarAtualizacoes(long offset, int timeoutSegundos, int limite) {
		try {
			RespostaUpdates resposta = restClient.get()
					.uri(uriBuilder -> uriBuilder
							.path(caminhoBot + "/getUpdates")
							.queryParam("offset", offset)
							.queryParam("timeout", timeoutSegundos)
							.queryParam("limit", limite)
							.queryParam("allowed_updates", "[\"message\"]")
							.build())
					.exchange((requisicao, respostaHttp) -> lerResposta(
							respostaHttp.getStatusCode(),
							respostaHttp.getBody(),
							RespostaUpdates.class));
			validarResposta(resposta == null ? null : resposta.comum());
			return resposta.result() == null ? List.of() : resposta.result();
		}
		catch (FalhaTelegramException exception) {
			throw exception;
		}
		catch (Exception exception) {
			throw new FalhaTelegramException(Tipo.TEMPORARIA, "Falha de comunicação com o Telegram.");
		}
	}

	@Override
	public void enviarMensagem(String chatId, String texto) {
		try {
			RespostaEnvio resposta = restClient.post()
					.uri(caminhoBot + "/sendMessage")
					.body(Map.of("chat_id", chatId, "text", texto))
					.exchange((requisicao, respostaHttp) -> lerResposta(
							respostaHttp.getStatusCode(),
							respostaHttp.getBody(),
							RespostaEnvio.class));
			validarResposta(resposta == null ? null : resposta.comum());
		}
		catch (FalhaTelegramException exception) {
			throw exception;
		}
		catch (Exception exception) {
			throw new FalhaTelegramException(Tipo.TEMPORARIA, "Falha de comunicação com o Telegram.");
		}
	}

	private <T extends RespostaComum> T lerResposta(
			HttpStatusCode status,
			java.io.InputStream corpo,
			Class<T> tipoResposta) throws IOException {
		T resposta = objectMapper.readValue(corpo, tipoResposta);
		if (resposta.comum().codigoErro() == null && status != null) {
			resposta.comum().definirCodigoErro(status.value());
		}
		return resposta;
	}

	private void validarResposta(RespostaApi resposta) {
		if (resposta != null && resposta.ok()) {
			return;
		}
		int codigo = resposta == null || resposta.codigoErro() == null ? 0 : resposta.codigoErro();
		String descricao = resposta == null || resposta.descricao() == null
				? ""
				: resposta.descricao().toLowerCase(Locale.ROOT);
		Integer retryAfter = resposta == null || resposta.parametros() == null
				? null
				: resposta.parametros().retryAfter();

		if (codigo == 429 || codigo >= 500 || codigo == 0) {
			throw new FalhaTelegramException(
					Tipo.TEMPORARIA,
					"Falha temporária na API do Telegram.",
					retryAfter == null ? null : Duration.ofSeconds(retryAfter));
		}
		if (codigo == 403
				|| descricao.contains("bot was blocked")
				|| descricao.contains("chat not found")
				|| descricao.contains("user is deactivated")) {
			throw new FalhaTelegramException(Tipo.DESTINO_INVALIDO, "Destino do Telegram inválido.");
		}
		throw new FalhaTelegramException(Tipo.PERMANENTE, "Requisição rejeitada pela API do Telegram.");
	}

	private String removerBarraFinal(String valor) {
		if (valor == null || valor.isBlank()) {
			return "https://api.telegram.org";
		}
		return valor.endsWith("/") ? valor.substring(0, valor.length() - 1) : valor;
	}

	private interface RespostaComum {
		RespostaApi comum();
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private static final class RespostaUpdates implements RespostaComum {
		public boolean ok;
		public List<TelegramUpdate> result;
		public String description;
		@JsonProperty("error_code")
		public Integer errorCode;
		public ParametrosResposta parameters;

		@Override
		public RespostaApi comum() {
			return new RespostaApi(ok, description, errorCode, parameters, this::setErrorCode);
		}

		public List<TelegramUpdate> result() {
			return result;
		}

		private void setErrorCode(Integer valor) {
			errorCode = valor;
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private static final class RespostaEnvio implements RespostaComum {
		public boolean ok;
		public String description;
		@JsonProperty("error_code")
		public Integer errorCode;
		public ParametrosResposta parameters;

		@Override
		public RespostaApi comum() {
			return new RespostaApi(ok, description, errorCode, parameters, this::setErrorCode);
		}

		private void setErrorCode(Integer valor) {
			errorCode = valor;
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record ParametrosResposta(@JsonProperty("retry_after") Integer retryAfter) {
	}

	private record RespostaApi(
			boolean ok,
			String descricao,
			Integer codigoErro,
			ParametrosResposta parametros,
			java.util.function.Consumer<Integer> atualizadorCodigo) {

		void definirCodigoErro(Integer codigo) {
			atualizadorCodigo.accept(codigo);
		}
	}
}
