package br.com.autocare.autocare.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class ConversaoAuthoritiesJwtTests {

	private final ConfiguracaoSeguranca configuracaoSeguranca = new ConfiguracaoSeguranca();

	@Test
	void deveConverterTipoUsuarioEmRole() {
		var converter = configuracaoSeguranca.jwtAuthenticationConverter();

		var autenticacaoProprietario = converter.convert(criarJwt("PROPRIETARIO"));
		var autenticacaoEmpresa = converter.convert(criarJwt("EMPRESA"));

		assertTrue(authorities(autenticacaoProprietario).contains("ROLE_PROPRIETARIO"));
		assertTrue(authorities(autenticacaoEmpresa).contains("ROLE_EMPRESA"));
	}

	private Jwt criarJwt(String tipoUsuario) {
		Instant agora = Instant.now();
		return Jwt.withTokenValue("token")
				.header("alg", "HS256")
				.subject("1")
				.claim("tipoUsuario", tipoUsuario)
				.issuedAt(agora)
				.expiresAt(agora.plusSeconds(3600))
				.build();
	}

	private Set<String> authorities(org.springframework.security.core.Authentication autenticacao) {
		return autenticacao.getAuthorities().stream()
				.map(authority -> authority.getAuthority())
				.collect(Collectors.toSet());
	}
}
