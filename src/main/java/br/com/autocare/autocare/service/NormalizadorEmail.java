package br.com.autocare.autocare.service;

import java.util.Locale;

public final class NormalizadorEmail {

	private NormalizadorEmail() {
	}

	public static String normalizar(String email) {
		return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
	}
}
