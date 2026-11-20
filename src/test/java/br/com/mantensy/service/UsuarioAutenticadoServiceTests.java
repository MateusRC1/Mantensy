package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import br.com.mantensy.entity.Usuario;
import br.com.mantensy.exception.UsuarioNaoAutenticadoException;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioAutenticadoServiceTests {

	@Mock
	private UsuarioRepository usuarioRepository;

	@AfterEach
	void limparContexto() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void deveObterUsuarioPeloSubjectDoJwt() {
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		usuario.setAtivo(true);
		when(usuarioRepository.findById(15L)).thenReturn(Optional.of(usuario));
		SecurityContextHolder.getContext().setAuthentication(criarAutenticacao("15"));
		UsuarioAutenticadoService service = new UsuarioAutenticadoService(usuarioRepository);

		assertEquals(15L, service.getUsuarioId());
		assertSame(usuario, service.getUsuario());
	}

	@Test
	void deveRejeitarContextoSemJwtOuComSubjectInvalido() {
		UsuarioAutenticadoService service = new UsuarioAutenticadoService(usuarioRepository);

		assertThrows(UsuarioNaoAutenticadoException.class, service::getUsuarioId);

		SecurityContextHolder.getContext().setAuthentication(criarAutenticacao("id-invalido"));
		assertThrows(UsuarioNaoAutenticadoException.class, service::getUsuarioId);
	}

	@Test
	void deveRejeitarUsuarioInativoMesmoComJwtValido() {
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		usuario.setAtivo(false);
		when(usuarioRepository.findById(15L)).thenReturn(Optional.of(usuario));
		SecurityContextHolder.getContext().setAuthentication(criarAutenticacao("15"));
		UsuarioAutenticadoService service = new UsuarioAutenticadoService(usuarioRepository);

		assertThrows(UsuarioNaoAutenticadoException.class, service::getUsuario);
	}

	@Test
	void deveRejeitarUsuarioComEmailExplicitamenteNaoVerificadoMesmoComJwtValido() {
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(false);
		when(usuarioRepository.findById(15L)).thenReturn(Optional.of(usuario));
		SecurityContextHolder.getContext().setAuthentication(criarAutenticacao("15"));
		UsuarioAutenticadoService service = new UsuarioAutenticadoService(usuarioRepository);

		assertThrows(UsuarioNaoAutenticadoException.class, service::getUsuario);
	}

	private JwtAuthenticationToken criarAutenticacao(String subject) {
		Instant agora = Instant.now();
		Jwt jwt = Jwt.withTokenValue("token")
				.header("alg", "HS256")
				.subject(subject)
				.issuedAt(agora)
				.expiresAt(agora.plusSeconds(60))
				.build();
		return new JwtAuthenticationToken(jwt, List.of());
	}
}
