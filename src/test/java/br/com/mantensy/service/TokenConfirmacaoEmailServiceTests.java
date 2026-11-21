package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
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

import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import br.com.mantensy.exception.TokenConfirmacaoEmailInvalidoException;
import br.com.mantensy.exception.EmailConfirmacaoIndisponivelException;
import br.com.mantensy.repository.TokenUsuarioCandidato;
import br.com.mantensy.repository.TokenUsuarioRepository;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class TokenConfirmacaoEmailServiceTests {

	private static final String TOKEN = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
	private static final String HASH = "a".repeat(64);

	@Mock
	private TokenUsuarioRepository tokenRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private GeradorTokenConfirmacaoEmail geradorToken;

	@Mock
	private IdentificadorTokenConfirmacaoEmail identificadorToken;

	private Clock clock;
	private TokenConfirmacaoEmailService service;

	@BeforeEach
	void configurar() {
		clock = Clock.fixed(Instant.parse("2026-11-19T20:00:00Z"), ZoneOffset.UTC);
		service = new TokenConfirmacaoEmailService(
				tokenRepository,
				usuarioRepository,
				geradorToken,
				identificadorToken,
				clock,
				24);
	}

	@Test
	void devePersistirSomenteHashAoGerarTokenParaWorker() {
		Usuario usuario = criarUsuario();
		usuario.setEmail("usuario@email.com");
		TokenUsuario anterior = criarToken(
				9L,
				usuario,
				LocalDateTime.of(2026, 11, 20, 20, 0));
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(usuario));
		when(geradorToken.gerar()).thenReturn(TOKEN);
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);
		when(tokenRepository.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
				1L,
				FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO)).thenReturn(List.of(anterior));

		var gerado = service.gerarParaEnvioCadastro(1L, "usuario@email.com");

		ArgumentCaptor<TokenUsuario> captor = ArgumentCaptor.forClass(TokenUsuario.class);
		verify(tokenRepository).save(captor.capture());
		assertEquals(HASH, captor.getValue().getTokenHash());
		assertNotEquals(TOKEN, captor.getValue().getTokenHash());
		assertEquals(FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO, captor.getValue().getFinalidade());
		assertEquals("usuario@email.com", captor.getValue().getEmailDestino());
		assertEquals(TOKEN, gerado.tokenPuro());
		assertEquals(24, gerado.validadeHoras());
		assertNotNull(anterior.getDataRevogacao());
	}

	@Test
	void devePreencherDestinoAtualAoGerarTokenDeCadastroSemDestinoInformado() {
		Usuario usuario = criarUsuario();
		usuario.setEmail("usuario@email.com");
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(usuario));
		when(geradorToken.gerar()).thenReturn(TOKEN);
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);

		service.gerarParaEnvioCadastro(1L, null);

		ArgumentCaptor<TokenUsuario> captor = ArgumentCaptor.forClass(TokenUsuario.class);
		verify(tokenRepository).save(captor.capture());
		assertEquals("usuario@email.com", captor.getValue().getEmailDestino());
	}

	@Test
	void deveConfirmarEmailERevogarOutrosTokensPendentes() {
		Usuario usuario = criarUsuario();
		TokenUsuario token = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		TokenUsuario outroToken = criarToken(11L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		prepararCandidato(token, usuario);
		when(tokenRepository.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
				1L,
				FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO)).thenReturn(List.of(outroToken));

		service.confirmar(TOKEN);

		assertTrue(usuario.isEmailEfetivamenteVerificado());
		assertNotNull(token.getDataUtilizacao());
		assertNotNull(outroToken.getDataRevogacao());
	}

	@Test
	void deveConfirmarAlteracaoMantendoTokenVinculadoAoEmailDestino() {
		Usuario usuario = criarUsuario();
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("novo@email.com");
		TokenUsuario token = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		token.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL);
		token.setEmailDestino("novo@email.com");
		prepararCandidato(token, usuario);
		when(tokenRepository.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
				1L,
				FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL)).thenReturn(List.of());

		service.confirmar(TOKEN);

		assertEquals("novo@email.com", usuario.getEmail());
		assertNull(usuario.getEmailPendente());
		assertTrue(Boolean.TRUE.equals(usuario.getEmailVerificado()));
		assertNotNull(token.getDataUtilizacao());
		verify(usuarioRepository).existsByEmailAndIdNot("novo@email.com", 1L);
		verify(usuarioRepository).saveAndFlush(usuario);
	}

	@Test
	void deveRejeitarAlteracaoQuandoEmailNaoEstaMaisDisponivelSemEstadoParcial() {
		Usuario usuario = criarUsuario();
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("novo@email.com");
		TokenUsuario token = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		token.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL);
		token.setEmailDestino("novo@email.com");
		prepararCandidato(token, usuario);
		when(usuarioRepository.existsByEmailAndIdNot("novo@email.com", 1L)).thenReturn(true);

		assertThrows(EmailConfirmacaoIndisponivelException.class, () -> service.confirmar(TOKEN));

		assertEquals("atual@email.com", usuario.getEmail());
		assertEquals("novo@email.com", usuario.getEmailPendente());
		assertNull(token.getDataUtilizacao());
		verify(usuarioRepository, never()).saveAndFlush(usuario);
	}

	@Test
	void deveRejeitarTokenDeAlteracaoParaEmailPendenteDiferente() {
		Usuario usuario = criarUsuario();
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("mais-novo@email.com");
		TokenUsuario token = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		token.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL);
		token.setEmailDestino("antigo@email.com");
		prepararCandidato(token, usuario);

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
		assertEquals("atual@email.com", usuario.getEmail());
		verify(usuarioRepository, never()).saveAndFlush(usuario);
	}

	@Test
	void deveRejeitarTokenInexistente() {
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);
		when(tokenRepository.findCandidatoByTokenHash(HASH)).thenReturn(Optional.empty());

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
	}

	@Test
	void deveRejeitarTokenDeVinculoTelegramNaConfirmacaoDeEmail() {
		Usuario usuario = criarUsuario();
		TokenUsuario token = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		token.setFinalidade(FinalidadeTokenUsuario.VINCULO_TELEGRAM);
		token.setEmailDestino(null);
		prepararCandidato(token, usuario);

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
		assertNull(token.getDataUtilizacao());
		assertFalse(Boolean.TRUE.equals(usuario.getEmailVerificado()));
	}

	@Test
	void deveRejeitarTokenExpiradoUtilizadoOuRevogado() {
		Usuario usuario = criarUsuario();
		TokenUsuario expirado = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 19, 19, 59));
		expirado.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL);
		prepararCandidato(expirado, usuario);
		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));

		TokenUsuario utilizado = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		utilizado.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL);
		utilizado.setDataUtilizacao(LocalDateTime.of(2026, 11, 19, 19, 0));
		prepararCandidato(utilizado, usuario);
		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));

		TokenUsuario revogado = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		revogado.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL);
		revogado.setDataRevogacao(LocalDateTime.of(2026, 11, 19, 19, 0));
		prepararCandidato(revogado, usuario);
		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
		assertFalse(Boolean.TRUE.equals(usuario.getEmailVerificado()));
	}

	@Test
	void deveRejeitarTokensHistoricosSemDestinoConsumidoOuRevogado() {
		Usuario usuario = criarUsuario();
		TokenUsuario consumido = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		consumido.setEmailDestino(null);
		consumido.setDataUtilizacao(LocalDateTime.of(2026, 11, 19, 19, 30));
		prepararCandidato(consumido, usuario);

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));

		TokenUsuario revogado = criarToken(11L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		revogado.setEmailDestino(null);
		revogado.setDataRevogacao(LocalDateTime.of(2026, 11, 19, 19, 40));
		prepararCandidato(revogado, usuario);

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
		assertFalse(Boolean.TRUE.equals(usuario.getEmailVerificado()));
	}

	private void prepararCandidato(TokenUsuario token, Usuario usuario) {
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);
		when(tokenRepository.findCandidatoByTokenHash(HASH))
				.thenReturn(Optional.of(new TokenUsuarioCandidato() {
					@Override
					public Long getId() {
						return token.getId();
					}

					@Override
					public Long getUsuarioId() {
						return usuario.getId();
					}
				}));
		when(usuarioRepository.findByIdParaAtualizacao(usuario.getId())).thenReturn(Optional.of(usuario));
		when(tokenRepository.findByIdParaAtualizacao(token.getId())).thenReturn(Optional.of(token));
	}

	private Usuario criarUsuario() {
		Usuario usuario = new Usuario();
		usuario.setId(1L);
		usuario.setEmail("usuario@email.com");
		usuario.setEmailVerificado(false);
		return usuario;
	}

	private TokenUsuario criarToken(Long id, Usuario usuario, LocalDateTime expiracao) {
		TokenUsuario token = new TokenUsuario();
		token.setId(id);
		token.setUsuario(usuario);
		token.setTokenHash(HASH);
		token.setFinalidade(FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO);
		token.setEmailDestino(usuario.getEmail());
		token.setDataCriacao(LocalDateTime.of(2026, 11, 19, 19, 0));
		token.setDataExpiracao(expiracao);
		return token;
	}
}
