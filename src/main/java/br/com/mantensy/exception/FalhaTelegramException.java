package br.com.mantensy.exception;

import java.time.Duration;

public class FalhaTelegramException extends RuntimeException {

	public enum Tipo {
		TEMPORARIA,
		DESTINO_INVALIDO,
		PERMANENTE
	}

	private final Tipo tipo;
	private final Duration retryAfter;

	public FalhaTelegramException(Tipo tipo, String mensagemSanitizada) {
		this(tipo, mensagemSanitizada, null);
	}

	public FalhaTelegramException(Tipo tipo, String mensagemSanitizada, Duration retryAfter) {
		super(mensagemSanitizada);
		this.tipo = tipo;
		this.retryAfter = retryAfter;
	}

	public Tipo getTipo() {
		return tipo;
	}

	public Duration getRetryAfter() {
		return retryAfter;
	}
}
