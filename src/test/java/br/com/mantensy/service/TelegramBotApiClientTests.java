package br.com.mantensy.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import br.com.mantensy.exception.FalhaTelegramException;
import tools.jackson.databind.json.JsonMapper;

class TelegramBotApiClientTests {

	@Test
	void getUpdatesEnviaOffsetEDesserializaMensagem() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
		servidor.expect(requestTo(containsString("/botTOKEN_TESTE/getUpdates?offset=42")))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"ok":true,"result":[{"update_id":42,"message":{"chat":{"id":123,"type":"private"},"text":"/status"}}]}
						""", MediaType.APPLICATION_JSON));
		TelegramBotApiClient client = new TelegramBotApiClient(
				builder, new JsonMapper(), "http://telegram.fake", "TOKEN_TESTE");

		List<TelegramUpdate> updates = client.buscarAtualizacoes(42L, 25, 50);

		assertEquals(1, updates.size());
		assertEquals(42L, updates.getFirst().updateId());
		assertEquals(123L, updates.getFirst().message().chat().id());
		servidor.verify();
	}

	@Test
	void sendMessageEnviaChatETextoSemParseMode() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
		servidor.expect(requestTo("http://telegram.fake/botTOKEN_TESTE/sendMessage"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json("{\"chat_id\":\"123\",\"text\":\"Mensagem simples\"}"))
				.andRespond(withSuccess("{\"ok\":true,\"result\":{}}", MediaType.APPLICATION_JSON));
		TelegramBotApiClient client = new TelegramBotApiClient(
				builder, new JsonMapper(), "http://telegram.fake", "TOKEN_TESTE");

		client.enviarMensagem("123", "Mensagem simples");

		servidor.verify();
	}

	@Test
	void rateLimitExpõeSomenteErroSanitizadoERetryAfter() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
		servidor.expect(requestTo("http://telegram.fake/botTOKEN_TESTE/sendMessage"))
				.andRespond(withTooManyRequests()
						.body("{\"ok\":false,\"error_code\":429,\"parameters\":{\"retry_after\":7}}")
						.contentType(MediaType.APPLICATION_JSON));
		TelegramBotApiClient client = new TelegramBotApiClient(
				builder, new JsonMapper(), "http://telegram.fake", "TOKEN_TESTE");

		FalhaTelegramException falha = assertThrows(
				FalhaTelegramException.class,
				() -> client.enviarMensagem("123", "Mensagem"));

		assertEquals(FalhaTelegramException.Tipo.TEMPORARIA, falha.getTipo());
		assertEquals(Duration.ofSeconds(7), falha.getRetryAfter());
		assertEquals("Falha temporária na API do Telegram.", falha.getMessage());
	}
}
