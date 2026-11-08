package br.com.mantensy.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class IdentificadorCodigoAutorizacao {

	private static final String ALGORITMO = "HmacSHA256";

	private final byte[] segredo;

	public IdentificadorCodigoAutorizacao(
			@Value("${mantensy.autorizacao-oficina.codigo-secret:}") String segredo) {
		if (segredo == null || segredo.isBlank()) {
			throw new IllegalStateException(
					"MANTENSY_AUTH_CODE_SECRET deve ser configurado para gerar códigos de autorização.");
		}
		this.segredo = segredo.getBytes(StandardCharsets.UTF_8);
	}

	public String gerar(String codigo) {
		String codigoNormalizado = codigo.trim().toUpperCase(Locale.ROOT);
		try {
			Mac mac = Mac.getInstance(ALGORITMO);
			mac.init(new SecretKeySpec(segredo, ALGORITMO));
			return HexFormat.of().formatHex(mac.doFinal(codigoNormalizado.getBytes(StandardCharsets.UTF_8)));
		}
		catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Não foi possível proteger o código de autorização.", exception);
		}
	}
}
