package br.com.mantensy.exception;

public class IntegracaoTelegramIndisponivelException extends RuntimeException {

	public IntegracaoTelegramIndisponivelException() {
		super("A integração com Telegram está indisponível no momento.");
	}
}
