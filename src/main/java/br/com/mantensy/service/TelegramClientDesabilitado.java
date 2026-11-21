package br.com.mantensy.service;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.com.mantensy.exception.FalhaTelegramException;
import br.com.mantensy.exception.FalhaTelegramException.Tipo;

@Component
@ConditionalOnProperty(
		prefix = "mantensy.telegram",
		name = "enabled",
		havingValue = "false",
		matchIfMissing = true)
public class TelegramClientDesabilitado implements TelegramClient {

	@Override
	public List<TelegramUpdate> buscarAtualizacoes(long offset, int timeoutSegundos, int limite) {
		return List.of();
	}

	@Override
	public void enviarMensagem(String chatId, String texto) {
		throw new FalhaTelegramException(Tipo.PERMANENTE, "A integração com Telegram está desabilitada.");
	}
}
