package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.mantensy.dto.LoginRequest;
import br.com.mantensy.dto.LoginResponse;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.CredenciaisInvalidasException;
import br.com.mantensy.exception.EmailNaoVerificadoException;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private AuthService authService;

	@BeforeEach
	void configurar() {
		authService = new AuthService(
				usuarioRepository,
				passwordEncoder,
				jwtService,
				usuarioAutenticadoService);
	}

	@Test
	void deveAutenticarUsuarioAtivoComSenhaValida() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(true);
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(true);
		when(jwtService.gerarToken(usuario)).thenReturn("token-assinado");
		when(jwtService.getExpiracaoEmSegundos()).thenReturn(28800L);

		LoginResponse response = authService.autenticar(request);

		assertEquals("token-assinado", response.getToken());
		assertEquals("Bearer", response.getTipoToken());
		assertEquals(28800L, response.getExpiraEmSegundos());
		assertEquals(usuario.getId(), response.getUsuario().getId());
		assertEquals(usuario.getNome(), response.getUsuario().getNome());
		assertEquals(usuario.getEmail(), response.getUsuario().getEmail());
		assertEquals(usuario.getTipoUsuario(), response.getUsuario().getTipoUsuario());
	}

	@Test
	void deveAutenticarUsuarioLegadoComEmailVerificadoNulo() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(true);
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(true);
		when(jwtService.gerarToken(usuario)).thenReturn("token-assinado");

		authService.autenticar(request);

		verify(jwtService).gerarToken(usuario);
	}

	@Test
	void deveImpedirLoginComEmailAindaNaoVerificado() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(true);
		usuario.setEmailVerificado(false);
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(true);

		assertThrows(EmailNaoVerificadoException.class, () -> authService.autenticar(request));

		verify(jwtService, never()).gerarToken(usuario);
	}

	@Test
	void deveAutenticarUsuarioComEmailConfirmado() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(true);
		usuario.setEmailVerificado(true);
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(true);
		when(jwtService.gerarToken(usuario)).thenReturn("token-assinado");

		authService.autenticar(request);

		verify(jwtService).gerarToken(usuario);
	}

	@Test
	void deveContinuarAutenticandoPeloEmailAtualEnquantoNovoEmailEstaPendente() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(true);
		usuario.setEmailVerificado(true);
		usuario.setEmailPendente("novo@email.com");
		when(usuarioRepository.findByEmail("usuario@email.com")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(true);
		when(jwtService.gerarToken(usuario)).thenReturn("token-assinado");

		LoginResponse response = authService.autenticar(request);

		verify(usuarioRepository).findByEmail("usuario@email.com");
		assertEquals("usuario@email.com", response.getUsuario().getEmail());
		assertEquals("novo@email.com", response.getUsuario().getEmailPendente());
	}

	@Test
	void deveNormalizarEmailAntesDoLogin() {
		LoginRequest request = new LoginRequest();
		request.setEmail(" Usuario@Email.COM ");
		request.setSenha("senha-segura");
		Usuario usuario = criarUsuario(true);
		when(usuarioRepository.findByEmail("usuario@email.com")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(true);
		when(jwtService.gerarToken(usuario)).thenReturn("token-assinado");

		authService.autenticar(request);

		verify(usuarioRepository).findByEmail("usuario@email.com");
	}

	@Test
	void deveRetornarMesmoErroParaEmailInexistente() {
		LoginRequest request = criarRequest();
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());

		CredenciaisInvalidasException exception = assertThrows(
				CredenciaisInvalidasException.class,
				() -> authService.autenticar(request));

		assertEquals("E-mail ou senha inválidos.", exception.getMessage());
		verify(passwordEncoder, never()).matches(request.getSenha(), "hash");
		verify(jwtService, never()).gerarToken(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void deveRetornarMesmoErroParaSenhaIncorreta() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(true);
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())).thenReturn(false);

		CredenciaisInvalidasException exception = assertThrows(
				CredenciaisInvalidasException.class,
				() -> authService.autenticar(request));

		assertEquals("E-mail ou senha inválidos.", exception.getMessage());
		verify(jwtService, never()).gerarToken(usuario);
	}

	@Test
	void deveImpedirLoginDeUsuarioInativo() {
		LoginRequest request = criarRequest();
		Usuario usuario = criarUsuario(false);
		when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(usuario));

		assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(request));

		verify(passwordEncoder, never()).matches(request.getSenha(), usuario.getSenhaHash());
		verify(jwtService, never()).gerarToken(usuario);
	}

	@Test
	void deveBuscarUsuarioAutenticadoSemExporSenha() {
		Usuario usuario = criarUsuario(true);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);

		var response = authService.buscarUsuarioAutenticado();

		assertEquals(usuario.getId(), response.getId());
		assertEquals(usuario.getNome(), response.getNome());
		assertEquals(usuario.getEmail(), response.getEmail());
		assertSame(usuario.getTipoUsuario(), response.getTipoUsuario());
	}

	@Test
	void deveRetornarNovoEmailEmMeAposConfirmacaoSemDependerDaClaimDoJwt() {
		Usuario usuario = criarUsuario(true);
		usuario.setEmail("novo@email.com");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);

		var response = authService.buscarUsuarioAutenticado();

		assertEquals("novo@email.com", response.getEmail());
	}

	private LoginRequest criarRequest() {
		LoginRequest request = new LoginRequest();
		request.setEmail("usuario@email.com");
		request.setSenha("senha-segura");
		return request;
	}

	private Usuario criarUsuario(boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(1L);
		usuario.setNome("Usuário Teste");
		usuario.setEmail("usuario@email.com");
		usuario.setSenhaHash("hash");
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(ativo);
		return usuario;
	}
}
