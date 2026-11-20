package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import br.com.mantensy.dto.AlteracaoEmailRequest;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.EmailConfirmacaoIndisponivelException;
import br.com.mantensy.exception.TokenConfirmacaoEmailInvalidoException;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.TokenConfirmacaoEmailRepository;
import br.com.mantensy.repository.UsuarioRepository;

@SpringBootTest
class AlteracaoEmailIntegracaoTests {

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private TokenConfirmacaoEmailService tokenService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private NotificacaoRepository notificacaoRepository;

	@Autowired
	private TokenConfirmacaoEmailRepository tokenRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private final List<Long> usuariosCriados = new ArrayList<>();
	private Usuario usuario;

	@BeforeEach
	void preparar() {
		usuario = persistirUsuario("atual-" + UUID.randomUUID() + "@teste.local");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
	}

	@AfterEach
	void limpar() {
		tokenRepository.deleteAll();
		notificacaoRepository.deleteAll();
		usuariosCriados.forEach(usuarioRepository::deleteById);
	}

	@Test
	void deveManterEmailAtualAteConfirmarTokenDeAlteracao() {
		String emailAtual = usuario.getEmail();
		String novoEmail = "novo-" + UUID.randomUUID() + "@teste.local";

		var resposta = usuarioService.alterarEmail(criarRequest(novoEmail));

		Usuario pendente = usuarioRepository.findById(usuario.getId()).orElseThrow();
		assertEquals(emailAtual, pendente.getEmail());
		assertEquals(novoEmail, pendente.getEmailPendente());
		assertEquals(emailAtual, resposta.getUsuario().getEmail());
		var notificacao = notificacaoRepository.findByUsuarioDestinatarioId(usuario.getId()).getFirst();
		assertEquals(EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL, notificacao.getEvento());
		assertEquals(novoEmail, notificacao.getDestino());

		String token = tokenService
				.gerarParaEnvioAlteracaoEmail(usuario.getId(), novoEmail).tokenPuro();
		tokenService.confirmar(token);

		Usuario confirmado = usuarioRepository.findById(usuario.getId()).orElseThrow();
		assertEquals(novoEmail, confirmado.getEmail());
		assertNull(confirmado.getEmailPendente());
		assertTrue(confirmado.isEmailEfetivamenteVerificado());
	}

	@Test
	void novaSolicitacaoDeveInvalidarTokenDaSolicitacaoAnterior() {
		String primeiroEmail = "primeiro-" + UUID.randomUUID() + "@teste.local";
		usuarioService.alterarEmail(criarRequest(primeiroEmail));
		String tokenAnterior = tokenService
				.gerarParaEnvioAlteracaoEmail(usuario.getId(), primeiroEmail).tokenPuro();

		String segundoEmail = "segundo-" + UUID.randomUUID() + "@teste.local";
		usuarioService.alterarEmail(criarRequest(segundoEmail));

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> tokenService.confirmar(tokenAnterior));
		Usuario atualizado = usuarioRepository.findById(usuario.getId()).orElseThrow();
		assertEquals(usuario.getEmail(), atualizado.getEmail());
		assertEquals(segundoEmail, atualizado.getEmailPendente());
	}

	@Test
	void confirmacaoDeveRevalidarUnicidadeSemAlterarEstadoParcial() {
		String emailAtual = usuario.getEmail();
		String novoEmail = "concorrente-" + UUID.randomUUID() + "@teste.local";
		usuarioService.alterarEmail(criarRequest(novoEmail));
		String token = tokenService
				.gerarParaEnvioAlteracaoEmail(usuario.getId(), novoEmail).tokenPuro();
		persistirUsuario(novoEmail);

		assertThrows(EmailConfirmacaoIndisponivelException.class, () -> tokenService.confirmar(token));

		Usuario inalterado = usuarioRepository.findById(usuario.getId()).orElseThrow();
		assertEquals(emailAtual, inalterado.getEmail());
		assertEquals(novoEmail, inalterado.getEmailPendente());
	}

	private Usuario persistirUsuario(String email) {
		Usuario novoUsuario = new Usuario();
		novoUsuario.setNome("Usuário Integração");
		novoUsuario.setEmail(email);
		novoUsuario.setSenhaHash(passwordEncoder.encode("senha-atual"));
		novoUsuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		novoUsuario.setAtivo(true);
		novoUsuario.setEmailVerificado(true);
		novoUsuario = usuarioRepository.saveAndFlush(novoUsuario);
		usuariosCriados.add(novoUsuario.getId());
		return novoUsuario;
	}

	private AlteracaoEmailRequest criarRequest(String novoEmail) {
		AlteracaoEmailRequest request = new AlteracaoEmailRequest();
		request.setNovoEmail(novoEmail);
		request.setSenhaAtual("senha-atual");
		return request;
	}
}
