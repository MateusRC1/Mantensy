package br.com.mantensy.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.service.TelegramUpdate.TelegramChat;
import br.com.mantensy.service.TelegramUpdate.TelegramMessage;

@ExtendWith(MockitoExtension.class)
class TelegramComandoServiceTests {

	@Mock
	private IntegracaoTelegramService integracaoService;
	@Mock
	private TelegramClient telegramClient;

	@Test
	void statusNaoExpõeDadosPessoais() {
		when(integracaoService.estaVinculado("123")).thenReturn(true);
		TelegramComandoService service = new TelegramComandoService(integracaoService, telegramClient);

		service.tratar(update("/status"));

		verify(telegramClient).enviarMensagem("123", "Seu Telegram está conectado ao Mantensy.");
	}

	@Test
	void desconectarDesativaVinculoEResponde() {
		when(integracaoService.desconectarPorChat("123")).thenReturn(true);
		TelegramComandoService service = new TelegramComandoService(integracaoService, telegramClient);

		service.tratar(update("/desconectar"));

		verify(integracaoService).desconectarPorChat("123");
		verify(telegramClient).enviarMensagem("123", "Telegram desconectado do Mantensy.");
	}

	private TelegramUpdate update(String texto) {
		return new TelegramUpdate(1L, new TelegramMessage(new TelegramChat(123L, "private"), texto));
	}
}
