package br.com.autocare.autocare.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import br.com.autocare.autocare.entity.Usuario;

@Service
public class JwtService {

	private final JwtEncoder jwtEncoder;
	private final Duration duracaoToken;

	public JwtService(
			JwtEncoder jwtEncoder,
			@Value("${autocare.jwt.expiracao-minutos}") long expiracaoMinutos) {
		if (expiracaoMinutos <= 0) {
			throw new IllegalStateException(
					"A configuração autocare.jwt.expiracao-minutos deve ser maior que zero.");
		}
		this.jwtEncoder = jwtEncoder;
		this.duracaoToken = Duration.ofMinutes(expiracaoMinutos);
	}

	public String gerarToken(Usuario usuario) {
		Instant emitidoEm = Instant.now();
		Instant expiraEm = emitidoEm.plus(duracaoToken);

		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(usuario.getId().toString())
				.claim("email", usuario.getEmail())
				.claim("tipoUsuario", usuario.getTipoUsuario().name())
				.issuedAt(emitidoEm)
				.expiresAt(expiraEm)
				.build();

		return jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
	}

	public long getExpiracaoEmSegundos() {
		return duracaoToken.toSeconds();
	}
}
