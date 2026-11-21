package br.com.mantensy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import br.com.mantensy.exception.FalhaTelegramException;
import br.com.mantensy.service.IntegracaoTelegramService.ResultadoVinculo;
import br.com.mantensy.service.TelegramUpdate.TelegramChat;
import br.com.mantensy.service.TelegramUpdate.TelegramMessage;

@Service
public class TelegramComandoService {

	private static final Logger LOGGER = LoggerFactory.getLogger(TelegramComandoService.class);
	private static final String PREFIXO_START = "/start ";

	private final IntegracaoTelegramService integracaoService;
	private final TelegramClient telegramClient;

	public TelegramComandoService(
			IntegracaoTelegramService integracaoService,
			TelegramClient telegramClient) {
		this.integracaoService = integracaoService;
		this.telegramClient = telegramClient;
	}

	public void tratar(TelegramUpdate update) {
		TelegramMessage mensagem = update.message();
		if (mensagem == null || mensagem.chat() == null || mensagem.text() == null) {
			return;
		}
		TelegramChat chat = mensagem.chat();
		String texto = mensagem.text().trim();
		String chatId = String.valueOf(chat.id());

		if (texto.startsWith(PREFIXO_START)) {
			ResultadoVinculo resultado = integracaoService.vincular(
					texto.substring(PREFIXO_START.length()).trim(),
					chatId,
					chat.type());
			if (resultado == ResultadoVinculo.CHAT_NAO_PRIVADO) {
				return;
			}
			responder(chatId, mensagemVinculo(resultado));
			return;
		}

		if (!"private".equals(chat.type())) {
			return;
		}
		if ("/status".equals(texto)) {
			responder(chatId, integracaoService.estaVinculado(chatId)
					? "Seu Telegram está conectado ao Mantensy."
					: "Este Telegram não está vinculado a uma conta Mantensy.");
		}
		else if ("/desconectar".equals(texto)) {
			boolean desconectado = integracaoService.desconectarPorChat(chatId);
			responder(chatId, desconectado
					? "Telegram desconectado do Mantensy."
					: "Este Telegram não está vinculado a uma conta Mantensy.");
		}
	}

	private String mensagemVinculo(ResultadoVinculo resultado) {
		return switch (resultado) {
			case SUCESSO -> """
					Telegram conectado ao Mantensy com sucesso.

					Você passará a receber por aqui seus próximos alertas de manutenção.""";
			case CHAT_VINCULADO_A_OUTRO_USUARIO ->
					"Esta conta do Telegram já está vinculada a outra conta Mantensy.";
			case TOKEN_INVALIDO, USUARIO_INVALIDO ->
					"Este link de conexão é inválido ou expirou. Gere um novo link no Mantensy.";
			case CHAT_NAO_PRIVADO -> "";
		};
	}

	private void responder(String chatId, String mensagem) {
		try {
			telegramClient.enviarMensagem(chatId, mensagem);
		}
		catch (FalhaTelegramException exception) {
			LOGGER.warn("Não foi possível enviar a resposta de um comando Telegram ({}).",
					exception.getTipo());
		}
	}
}
