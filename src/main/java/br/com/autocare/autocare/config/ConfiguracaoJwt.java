package br.com.autocare.autocare.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;

@Configuration
public class ConfiguracaoJwt {

	private static final int TAMANHO_MINIMO_SEGREDO_BYTES = 32;

	@Bean
	public SecretKey chaveJwt(@Value("${autocare.jwt.secret}") String segredo) {
		if (!StringUtils.hasText(segredo)) {
			throw new IllegalStateException(
					"A variável de ambiente JWT_SECRET é obrigatória para assinar os tokens.");
		}

		byte[] bytesSegredo = segredo.getBytes(StandardCharsets.UTF_8);
		if (bytesSegredo.length < TAMANHO_MINIMO_SEGREDO_BYTES) {
			throw new IllegalStateException(
					"A variável de ambiente JWT_SECRET deve possuir pelo menos 32 bytes.");
		}

		return new SecretKeySpec(bytesSegredo, "HmacSHA256");
	}

	@Bean
	public JwtEncoder jwtEncoder(SecretKey chaveJwt) {
		return NimbusJwtEncoder.withSecretKey(chaveJwt)
				.algorithm(MacAlgorithm.HS256)
				.build();
	}

	@Bean
	public JwtDecoder jwtDecoder(SecretKey chaveJwt) {
		return NimbusJwtDecoder.withSecretKey(chaveJwt)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
	}
}
