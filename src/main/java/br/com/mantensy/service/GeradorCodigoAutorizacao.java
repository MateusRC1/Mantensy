package br.com.mantensy.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class GeradorCodigoAutorizacao {

	private static final int TAMANHO_CODIGO = 8;
	private static final char[] CARACTERES_CODIGO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ".toCharArray();

	private final SecureRandom secureRandom = new SecureRandom();

	public String gerar() {
		StringBuilder codigo = new StringBuilder(TAMANHO_CODIGO);
		for (int indice = 0; indice < TAMANHO_CODIGO; indice++) {
			codigo.append(CARACTERES_CODIGO[secureRandom.nextInt(CARACTERES_CODIGO.length)]);
		}
		return codigo.toString();
	}
}
