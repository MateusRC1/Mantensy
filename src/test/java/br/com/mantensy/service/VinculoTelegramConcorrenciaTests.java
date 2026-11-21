package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.TokenUsuarioRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.service.IntegracaoTelegramService.ResultadoVinculo;

@SpringBootTest
class VinculoTelegramConcorrenciaTests {

	@Autowired
	private IntegracaoTelegramService integracaoService;

	@Autowired
	private GeradorTokenVinculoTelegram geradorToken;

	@Autowired
	private TokenUsuarioRepository tokenRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void limparTokens() {
		tokenRepository.deleteAll();
	}

	@Test
	void doisUsuariosConcorrentesNaoPodemVincularOMesmoChat() throws Exception {
		Usuario primeiroUsuario = persistirUsuario();
		Usuario segundoUsuario = persistirUsuario();
		String primeiroToken = criarToken(primeiroUsuario);
		String segundoToken = criarToken(segundoUsuario);
		String chatId = String.valueOf(System.nanoTime());
		CountDownLatch inicio = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<ResultadoVinculo> primeiro = executor.submit(
					() -> vincularAposSinal(inicio, primeiroToken, chatId));
			Future<ResultadoVinculo> segundo = executor.submit(
					() -> vincularAposSinal(inicio, segundoToken, chatId));
			inicio.countDown();

			List<ResultadoVinculo> resultados = List.of(
					primeiro.get(10, TimeUnit.SECONDS),
					segundo.get(10, TimeUnit.SECONDS));

			assertEquals(1, resultados.stream().filter(ResultadoVinculo.SUCESSO::equals).count());
			assertEquals(1, resultados.stream()
					.filter(ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO::equals).count());
			assertEquals(1, usuarioRepository.findAll().stream()
					.filter(usuario -> chatId.equals(usuario.getTelegramChatId())).count());
		}
		finally {
			executor.shutdownNow();
		}
	}

	@Test
	void mesmoTokenConcorrenteEhConsumidoUmaUnicaVez() throws Exception {
		Usuario usuario = persistirUsuario();
		String token = criarToken(usuario);
		String chatId = String.valueOf(System.nanoTime());
		CountDownLatch inicio = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<ResultadoVinculo> primeiro = executor.submit(
					() -> vincularAposSinal(inicio, token, chatId));
			Future<ResultadoVinculo> segundo = executor.submit(
					() -> vincularAposSinal(inicio, token, chatId));
			inicio.countDown();

			List<ResultadoVinculo> resultados = List.of(
					primeiro.get(10, TimeUnit.SECONDS),
					segundo.get(10, TimeUnit.SECONDS));

			assertEquals(1, resultados.stream().filter(ResultadoVinculo.SUCESSO::equals).count());
			assertEquals(1, resultados.stream().filter(ResultadoVinculo.TOKEN_INVALIDO::equals).count());
			assertEquals(1, tokenRepository.findAll().stream()
					.filter(tokenPersistido -> tokenPersistido.getDataUtilizacao() != null).count());
		}
		finally {
			executor.shutdownNow();
		}
	}

	private ResultadoVinculo vincularAposSinal(
			CountDownLatch inicio,
			String token,
			String chatId) throws InterruptedException {
		inicio.await(5, TimeUnit.SECONDS);
		return integracaoService.vincular(token, chatId, "private");
	}

	private String criarToken(Usuario usuario) {
		GeradorTokenVinculoTelegram.TokenGerado tokenGerado = geradorToken.gerar();
		TokenUsuario token = new TokenUsuario();
		token.setUsuario(usuario);
		token.setTokenHash(tokenGerado.tokenHash());
		token.setFinalidade(FinalidadeTokenUsuario.VINCULO_TELEGRAM);
		token.setDataCriacao(LocalDateTime.now());
		token.setDataExpiracao(LocalDateTime.now().plusMinutes(10));
		tokenRepository.saveAndFlush(token);
		return tokenGerado.tokenPuro();
	}

	private Usuario persistirUsuario() {
		Usuario usuario = new Usuario();
		usuario.setNome("Usuário Telegram");
		usuario.setEmail("telegram-" + UUID.randomUUID() + "@teste.local");
		usuario.setSenhaHash(passwordEncoder.encode("senha-segura"));
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(true);
		return usuarioRepository.saveAndFlush(usuario);
	}
}
