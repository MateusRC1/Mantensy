package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.dto.VinculoTelegramResponse;
import br.com.mantensy.entity.IntegracaoTelegram;
import br.com.mantensy.entity.TokenVinculoTelegram;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.repository.IntegracaoTelegramRepository;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.TokenVinculoTelegramRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.service.IntegracaoTelegramService.ResultadoVinculo;

@ExtendWith(MockitoExtension.class)
class IntegracaoTelegramServiceTests {

	private static final Clock CLOCK = Clock.fixed(
			Instant.parse("2026-11-21T15:00:00Z"), ZoneOffset.UTC);
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 21, 15, 0);

	@Mock
	private IntegracaoTelegramRepository integracaoRepository;
	@Mock
	private TokenVinculoTelegramRepository tokenRepository;
	@Mock
	private NotificacaoRepository notificacaoRepository;
	@Mock
	private UsuarioRepository usuarioRepository;
	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private GeradorTokenVinculoTelegram gerador;
	private IntegracaoTelegramService service;
	private Usuario proprietario;

	@BeforeEach
	void configurar() {
		gerador = new GeradorTokenVinculoTelegram();
		service = new IntegracaoTelegramService(
				integracaoRepository,
				tokenRepository,
				notificacaoRepository,
				usuarioRepository,
				usuarioAutenticadoService,
				gerador,
				CLOCK,
				true,
				"MantensyBot",
				10);
		proprietario = usuario(1L, TipoUsuario.PROPRIETARIO, true);
	}

	@Test
	void proprietarioGeraTokenComApenasHashPersistidoERevogaAnterior() {
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));

		VinculoTelegramResponse resposta = service.gerarVinculo();

		String tokenPuro = resposta.url().substring(resposta.url().indexOf("start=") + 6);
		ArgumentCaptor<TokenVinculoTelegram> captor = ArgumentCaptor.forClass(TokenVinculoTelegram.class);
		verify(tokenRepository).save(captor.capture());
		verify(tokenRepository).revogarValidosDoUsuario(1L, AGORA);
		assertEquals(43, tokenPuro.length());
		assertNotEquals(tokenPuro, captor.getValue().getTokenHash());
		assertEquals(gerador.calcularHash(tokenPuro), captor.getValue().getTokenHash());
		assertEquals(AGORA.plusMinutes(10), resposta.expiraEm());
	}

	@Test
	void empresaNaoPodeGerarToken() {
		Usuario empresa = usuario(2L, TipoUsuario.EMPRESA, true);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(empresa);
		when(usuarioRepository.findByIdParaAtualizacao(2L)).thenReturn(Optional.of(empresa));

		assertThrows(AcessoNegadoException.class, service::gerarVinculo);
		verify(tokenRepository, never()).save(any());
	}

	@Test
	void startValidoCriaVinculoEMarcaTokenUtilizado() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenVinculoTelegram token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		when(tokenRepository.findByTokenHashParaAtualizacao(gerador.calcularHash(tokenPuro)))
				.thenReturn(Optional.of(token));
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(integracaoRepository.findAtivaByChatIdParaAtualizacao("12345"))
				.thenReturn(Optional.empty());
		when(integracaoRepository.findByUsuarioIdParaAtualizacao(1L)).thenReturn(Optional.empty());

		ResultadoVinculo resultado = service.vincular(tokenPuro, "12345", "private");

		assertEquals(ResultadoVinculo.SUCESSO, resultado);
		assertEquals(AGORA, token.getDataUtilizacao());
		ArgumentCaptor<IntegracaoTelegram> captor = ArgumentCaptor.forClass(IntegracaoTelegram.class);
		verify(integracaoRepository).save(captor.capture());
		assertEquals("12345", captor.getValue().getChatId());
		assertTrue(captor.getValue().getAtivo());
	}

	@Test
	void tokenExpiradoRevogadoOuUtilizadoEhRejeitado() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenVinculoTelegram token = token(tokenPuro, proprietario, AGORA);
		when(tokenRepository.findByTokenHashParaAtualizacao(gerador.calcularHash(tokenPuro)))
				.thenReturn(Optional.of(token));

		assertEquals(ResultadoVinculo.TOKEN_INVALIDO,
				service.vincular(tokenPuro, "12345", "private"));
		verify(integracaoRepository, never()).save(any());
	}

	@Test
	void grupoNaoVinculaNemConsultaToken() {
		String tokenPuro = gerador.gerar().tokenPuro();

		assertEquals(ResultadoVinculo.CHAT_NAO_PRIVADO,
				service.vincular(tokenPuro, "-100", "group"));
		verify(tokenRepository, never()).findByTokenHashParaAtualizacao(any());
	}

	@Test
	void chatAtivoDeOutroUsuarioNaoEhTransferido() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenVinculoTelegram token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		Usuario outro = usuario(2L, TipoUsuario.PROPRIETARIO, true);
		IntegracaoTelegram existente = integracao(outro, "12345", true);
		when(tokenRepository.findByTokenHashParaAtualizacao(gerador.calcularHash(tokenPuro)))
				.thenReturn(Optional.of(token));
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(integracaoRepository.findAtivaByChatIdParaAtualizacao("12345"))
				.thenReturn(Optional.of(existente));

		assertEquals(ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO,
				service.vincular(tokenPuro, "12345", "private"));
		assertEquals(null, token.getDataUtilizacao());
		verify(integracaoRepository, never()).save(any());
	}

	@Test
	void desconectarCancelaSomentePendenciasTelegram() {
		IntegracaoTelegram integracao = integracao(proprietario, "12345", true);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(integracaoRepository.findByUsuarioIdParaAtualizacao(1L))
				.thenReturn(Optional.of(integracao));

		service.desconectarUsuarioAutenticado();

		assertFalse(integracao.getAtivo());
		assertEquals(null, integracao.getChatId());
		assertNotNull(integracao.getDataDesvinculo());
		verify(notificacaoRepository).cancelarPendentesDoUsuarioECanal(
				eq(1L), eq(CanalNotificacao.TELEGRAM),
				eq(StatusNotificacao.PENDENTE), eq(StatusNotificacao.CANCELADA));
	}

	private TokenVinculoTelegram token(String tokenPuro, Usuario usuario, LocalDateTime expiraEm) {
		TokenVinculoTelegram token = new TokenVinculoTelegram();
		token.setUsuario(usuario);
		token.setTokenHash(gerador.calcularHash(tokenPuro));
		token.setDataCriacao(AGORA.minusMinutes(1));
		token.setDataExpiracao(expiraEm);
		return token;
	}

	private Usuario usuario(Long id, TipoUsuario tipo, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(tipo);
		usuario.setAtivo(ativo);
		return usuario;
	}

	private IntegracaoTelegram integracao(Usuario usuario, String chatId, boolean ativa) {
		IntegracaoTelegram integracao = new IntegracaoTelegram();
		integracao.setId(usuario.getId());
		integracao.setUsuario(usuario);
		integracao.setChatId(chatId);
		integracao.setAtivo(ativa);
		integracao.setDataVinculo(AGORA.minusDays(1));
		return integracao;
	}
}
