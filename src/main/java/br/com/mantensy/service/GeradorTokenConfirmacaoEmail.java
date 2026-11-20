package br.com.mantensy.service;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

@Component
public class GeradorTokenConfirmacaoEmail {

	private static final int TAMANHO_TOKEN_BYTES = 32;

	private final SecureRandom secureRandom = new SecureRandom();

	public String gerar() {
		byte[] bytes = new byte[TAMANHO_TOKEN_BYTES];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
