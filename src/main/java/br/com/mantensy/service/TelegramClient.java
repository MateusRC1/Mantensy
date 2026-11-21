package br.com.mantensy.service;

import java.util.List;

public interface TelegramClient {

	List<TelegramUpdate> buscarAtualizacoes(long offset, int timeoutSegundos, int limite);

	void enviarMensagem(String chatId, String texto);
}
