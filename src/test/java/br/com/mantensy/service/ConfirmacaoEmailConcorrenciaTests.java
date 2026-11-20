package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.mantensy.entity.TokenConfirmacaoEmail;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.FinalidadeTokenConfirmacaoEmail;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.TokenConfirmacaoEmailInvalidoException;
import br.com.mantensy.repository.TokenConfirmacaoEmailRepository;
import br.com.mantensy.repository.UsuarioRepository;

@SpringBootTest
class ConfirmacaoEmailConcorrenciaTests {

	@Autowired
	private TokenConfirmacaoEmailService tokenService;

	@Autowired
	private TokenConfirmacaoEmailRepository tokenRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void limparTokens() {
		tokenRepository.deleteAll();
	}

	@Test
	void doisTokensConcorrentesDoMesmoUsuarioDevemPermitirSomenteUmaConfirmacao() throws Exception {
		Usuario usuario = persistirUsuario();
		String primeiroToken = tokenService
				.gerarParaEnvioCadastro(usuario.getId(), usuario.getEmail()).tokenPuro();
		String segundoToken = tokenService
				.gerarParaEnvioCadastro(usuario.getId(), usuario.getEmail()).tokenPuro();
		CountDownLatch inicio = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Boolean> primeiro = executor.submit(() -> confirmarAposSinal(inicio, primeiroToken));
			Future<Boolean> segundo = executor.submit(() -> confirmarAposSinal(inicio, segundoToken));
			inicio.countDown();

			long sucessos = List.of(
					primeiro.get(10, TimeUnit.SECONDS),
					segundo.get(10, TimeUnit.SECONDS)).stream().filter(Boolean::booleanValue).count();

			assertEquals(1, sucessos);
			assertTrue(usuarioRepository.findById(usuario.getId()).orElseThrow().isEmailEfetivamenteVerificado());
			List<TokenConfirmacaoEmail> tokens = tokenRepository
					.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
							usuario.getId(),
							FinalidadeTokenConfirmacaoEmail.CADASTRO);
			assertTrue(tokens.isEmpty());
		}
		finally {
			executor.shutdownNow();
		}
	}

	private boolean confirmarAposSinal(CountDownLatch inicio, String token) throws InterruptedException {
		inicio.await(5, TimeUnit.SECONDS);
		try {
			tokenService.confirmar(token);
			return true;
		}
		catch (TokenConfirmacaoEmailInvalidoException exception) {
			return false;
		}
	}

	private Usuario persistirUsuario() {
		Usuario usuario = new Usuario();
		usuario.setNome("Usuário Confirmação");
		usuario.setEmail("confirmacao-" + UUID.randomUUID() + "@teste.local");
		usuario.setSenhaHash(passwordEncoder.encode("senha-segura"));
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(false);
		return usuarioRepository.saveAndFlush(usuario);
	}
}
