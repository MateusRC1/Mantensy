package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.Instant;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import br.com.autocare.autocare.config.ConfiguracaoJwt;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.enums.TipoUsuario;

class JwtServiceTests {

	private static final String SEGREDO = "01234567890123456789012345678901";

	private ConfiguracaoJwt configuracaoJwt;

	@BeforeEach
	void configurar() {
		configuracaoJwt = new ConfiguracaoJwt();
	}

	@Test
	void deveGerarTokenAssinadoComClaimsNecessariasEOitoHorasDeDuracao() {
		SecretKey chave = configuracaoJwt.chaveJwt(SEGREDO);
		JwtDecoder decoder = configuracaoJwt.jwtDecoder(chave);
		JwtService jwtService = new JwtService(configuracaoJwt.jwtEncoder(chave), 480);
		Usuario usuario = criarUsuario();

		Jwt jwt = decoder.decode(jwtService.gerarToken(usuario));

		assertEquals("1", jwt.getSubject());
		assertEquals(usuario.getEmail(), jwt.getClaimAsString("email"));
		assertEquals("PROPRIETARIO", jwt.getClaimAsString("tipoUsuario"));
		assertNotNull(jwt.getIssuedAt());
		assertNotNull(jwt.getExpiresAt());
		assertEquals(28800L, Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()).toSeconds());
		assertEquals(28800L, jwtService.getExpiracaoEmSegundos());
	}

	@Test
	void deveRejeitarTokenValidadoComOutraAssinatura() {
		SecretKey chaveEmissora = configuracaoJwt.chaveJwt(SEGREDO);
		JwtService jwtService = new JwtService(configuracaoJwt.jwtEncoder(chaveEmissora), 480);
		SecretKey outraChave = configuracaoJwt.chaveJwt("abcdefghijklmnopqrstuvwxyz123456");
		JwtDecoder outroDecoder = configuracaoJwt.jwtDecoder(outraChave);
		String token = jwtService.gerarToken(criarUsuario());

		assertThrows(JwtException.class, () -> outroDecoder.decode(token));
	}

	@Test
	void deveRejeitarTokenExpirado() {
		SecretKey chave = configuracaoJwt.chaveJwt(SEGREDO);
		JwtEncoder encoder = configuracaoJwt.jwtEncoder(chave);
		JwtDecoder decoder = configuracaoJwt.jwtDecoder(chave);
		Instant agora = Instant.now();
		JwtClaimsSet claimsExpiradas = JwtClaimsSet.builder()
				.subject("1")
				.issuedAt(agora.minus(Duration.ofHours(2)))
				.expiresAt(agora.minus(Duration.ofHours(1)))
				.build();
		String tokenExpirado = encoder.encode(JwtEncoderParameters.from(claimsExpiradas))
				.getTokenValue();

		assertThrows(JwtException.class, () -> decoder.decode(tokenExpirado));
	}

	@Test
	void deveRejeitarTokenMalformado() {
		SecretKey chave = configuracaoJwt.chaveJwt(SEGREDO);
		JwtDecoder decoder = configuracaoJwt.jwtDecoder(chave);

		assertThrows(JwtException.class, () -> decoder.decode("token-malformado"));
	}

	@Test
	void deveFalharSemSegredoOuComSegredoCurto() {
		assertThrows(IllegalStateException.class, () -> configuracaoJwt.chaveJwt(""));
		assertThrows(IllegalStateException.class, () -> configuracaoJwt.chaveJwt("segredo-curto"));
	}

	private Usuario criarUsuario() {
		Usuario usuario = new Usuario();
		usuario.setId(1L);
		usuario.setNome("Usuário Teste");
		usuario.setEmail("usuario@email.com");
		usuario.setSenhaHash("hash-que-nao-vai-para-o-token");
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		return usuario;
	}
}
