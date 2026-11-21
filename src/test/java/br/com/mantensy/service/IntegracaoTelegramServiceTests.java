package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import br.com.mantensy.dto.VinculoTelegramResponse;
import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.TokenUsuarioCandidato;
import br.com.mantensy.repository.TokenUsuarioRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.service.IntegracaoTelegramService.ResultadoVinculo;

@ExtendWith(MockitoExtension.class)
class IntegracaoTelegramServiceTests {

	private static final Clock CLOCK = Clock.fixed(
			Instant.parse("2026-11-21T15:00:00Z"), ZoneOffset.UTC);
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 21, 15, 0);

	@Mock
	private TokenUsuarioRepository tokenRepository;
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
		VinculoTelegramTransacionalService executor = new VinculoTelegramTransacionalService(
				usuarioRepository, tokenRepository, notificacaoRepository, CLOCK);
		service = new IntegracaoTelegramService(
				tokenRepository,
				notificacaoRepository,
				usuarioRepository,
				executor,
				usuarioAutenticadoService,
				gerador,
				CLOCK,
				true,
				"MantensyBot",
				10);
		proprietario = usuario(1L, TipoUsuario.PROPRIETARIO, true);
	}

	@Test
	void proprietarioGeraTokenComApenasHashPersistidoERevogaAnteriorDaMesmaFinalidade() {
		TokenUsuario anterior = token("hash-anterior", proprietario, AGORA.plusMinutes(5));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
				1L, FinalidadeTokenUsuario.VINCULO_TELEGRAM)).thenReturn(List.of(anterior));

		VinculoTelegramResponse resposta = service.gerarVinculo();

		String tokenPuro = resposta.url().substring(resposta.url().indexOf("start=") + 6);
		ArgumentCaptor<TokenUsuario> captor = ArgumentCaptor.forClass(TokenUsuario.class);
		verify(tokenRepository).save(captor.capture());
		assertNotNull(anterior.getDataRevogacao());
		assertEquals(43, tokenPuro.length());
		assertNotEquals(tokenPuro, captor.getValue().getTokenHash());
		assertEquals(gerador.calcularHash(tokenPuro), captor.getValue().getTokenHash());
		assertEquals(FinalidadeTokenUsuario.VINCULO_TELEGRAM, captor.getValue().getFinalidade());
		assertNull(captor.getValue().getEmailDestino());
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
	void startValidoVinculaUsuarioEMarcaTokenUtilizado() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenUsuario token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		prepararCandidato(token);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(token));
		when(usuarioRepository.findByTelegramChatId("12345")).thenReturn(Optional.empty());

		ResultadoVinculo resultado = service.vincular(tokenPuro, "12345", "private");

		assertEquals(ResultadoVinculo.SUCESSO, resultado);
		assertEquals(AGORA, token.getDataUtilizacao());
		assertEquals("12345", proprietario.getTelegramChatId());
		assertEquals(AGORA, proprietario.getTelegramDataVinculo());
		assertNull(proprietario.getTelegramDataDesvinculo());
		verify(usuarioRepository).saveAndFlush(proprietario);
	}

	@Test
	void finalidadeDeEmailNaoPodeVincularTelegram() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenUsuario token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		token.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO);
		token.setEmailDestino("usuario@email.com");
		prepararCandidato(token);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(token));

		assertEquals(ResultadoVinculo.TOKEN_INVALIDO,
				service.vincular(tokenPuro, "12345", "private"));
		assertNull(token.getDataUtilizacao());
	}

	@Test
	void tokenExpiradoEhRejeitado() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenUsuario token = token(tokenPuro, proprietario, AGORA);
		prepararCandidato(token);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(token));

		assertEquals(ResultadoVinculo.TOKEN_INVALIDO,
				service.vincular(tokenPuro, "12345", "private"));
		verify(usuarioRepository, never()).saveAndFlush(any());
	}

	@Test
	void grupoNaoVinculaNemConsultaToken() {
		String tokenPuro = gerador.gerar().tokenPuro();

		assertEquals(ResultadoVinculo.CHAT_NAO_PRIVADO,
				service.vincular(tokenPuro, "-100", "group"));
		verify(tokenRepository, never()).findCandidatoByTokenHash(any());
	}

	@Test
	void chatDeOutroUsuarioNaoEhTransferido() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenUsuario token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		Usuario outro = usuario(2L, TipoUsuario.PROPRIETARIO, true);
		outro.setTelegramChatId("12345");
		prepararCandidato(token);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(token));
		when(usuarioRepository.findByTelegramChatId("12345")).thenReturn(Optional.of(outro));

		assertEquals(ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO,
				service.vincular(tokenPuro, "12345", "private"));
		assertNull(token.getDataUtilizacao());
		verify(usuarioRepository, never()).saveAndFlush(any());
	}

	@Test
	void violacaoConcorrenteDeUnicidadeRetornaRespostaGenerica() {
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenUsuario token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		prepararCandidato(token);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(token));
		when(usuarioRepository.findByTelegramChatId("12345")).thenReturn(Optional.empty());
		when(usuarioRepository.saveAndFlush(proprietario))
				.thenThrow(new DataIntegrityViolationException("uk_usuario_telegram_chat"));

		assertEquals(ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO,
				service.vincular(tokenPuro, "12345", "private"));
	}

	@Test
	void reconectarAtualizaDatasECancelaPendenciasDoChatAnterior() {
		proprietario.setTelegramChatId("11111");
		proprietario.setTelegramDataVinculo(AGORA.minusDays(1));
		String tokenPuro = gerador.gerar().tokenPuro();
		TokenUsuario token = token(tokenPuro, proprietario, AGORA.plusMinutes(5));
		prepararCandidato(token);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));
		when(tokenRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(token));
		when(usuarioRepository.findByTelegramChatId("22222")).thenReturn(Optional.empty());

		assertEquals(ResultadoVinculo.SUCESSO,
				service.vincular(tokenPuro, "22222", "private"));
		assertEquals("22222", proprietario.getTelegramChatId());
		assertEquals(AGORA, proprietario.getTelegramDataVinculo());
		assertNull(proprietario.getTelegramDataDesvinculo());
		verificarCancelamentoPendente();
	}

	@Test
	void desconectarLimpaChatPreencheDataECancelaSomenteTelegram() {
		proprietario.setTelegramChatId("12345");
		proprietario.setTelegramDataVinculo(AGORA.minusDays(1));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(proprietario));

		service.desconectarUsuarioAutenticado();

		assertNull(proprietario.getTelegramChatId());
		assertEquals(AGORA, proprietario.getTelegramDataDesvinculo());
		verificarCancelamentoPendente();
	}

	private void prepararCandidato(TokenUsuario token) {
		when(tokenRepository.findCandidatoByTokenHash(token.getTokenHash()))
				.thenReturn(Optional.of(new TokenUsuarioCandidato() {
					@Override
					public Long getId() {
						return token.getId();
					}

					@Override
					public Long getUsuarioId() {
						return token.getUsuario().getId();
					}
				}));
	}

	private TokenUsuario token(String tokenPuro, Usuario usuario, LocalDateTime expiraEm) {
		TokenUsuario token = new TokenUsuario();
		token.setId(10L);
		token.setUsuario(usuario);
		token.setTokenHash(tokenPuro.length() == 43 ? gerador.calcularHash(tokenPuro) : tokenPuro);
		token.setFinalidade(FinalidadeTokenUsuario.VINCULO_TELEGRAM);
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

	private void verificarCancelamentoPendente() {
		verify(notificacaoRepository).cancelarPendentesDoUsuarioECanal(
				eq(1L), eq(CanalNotificacao.TELEGRAM),
				eq(StatusNotificacao.PENDENTE), eq(StatusNotificacao.CANCELADA));
	}
}
