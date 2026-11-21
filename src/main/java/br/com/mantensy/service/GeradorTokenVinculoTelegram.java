package br.com.mantensy.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Component;

@Component
public class GeradorTokenVinculoTelegram {

	private static final int TAMANHO_TOKEN_BYTES = 32;
	private final SecureRandom secureRandom = new SecureRandom();

	public TokenGerado gerar() {
		byte[] bytes = new byte[TAMANHO_TOKEN_BYTES];
		secureRandom.nextBytes(bytes);
		String tokenPuro = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		return new TokenGerado(tokenPuro, calcularHash(tokenPuro));
	}

	public String calcularHash(String tokenPuro) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(tokenPuro.getBytes(StandardCharsets.US_ASCII)));
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 não está disponível.", exception);
		}
	}

	public record TokenGerado(String tokenPuro, String tokenHash) {
	}
}
