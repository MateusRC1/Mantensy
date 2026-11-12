package br.com.mantensy.service;

import java.util.Locale;
import java.util.regex.Pattern;

import br.com.mantensy.exception.PlacaInvalidaException;

public final class NormalizadorPlaca {

	private static final Pattern FORMATO_PLACA = Pattern.compile(
			"^[A-Z]{3}-?(?:[0-9]{4}|[0-9][A-Z][0-9]{2})$",
			Pattern.CASE_INSENSITIVE);

	private NormalizadorPlaca() {
	}

	public static boolean ehValida(String placa) {
		if (placa == null || placa.isBlank()) {
			return false;
		}

		return FORMATO_PLACA.matcher(placa.trim()).matches();
	}

	public static String normalizar(String placa) {
		if (!ehValida(placa)) {
			throw new PlacaInvalidaException();
		}

		return placa.trim()
				.replace("-", "")
				.toUpperCase(Locale.ROOT);
	}
}
