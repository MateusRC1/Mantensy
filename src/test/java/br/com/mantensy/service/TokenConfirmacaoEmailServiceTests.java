package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

import br.com.mantensy.entity.TokenConfirmacaoEmail;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.FinalidadeTokenConfirmacaoEmail;
import br.com.mantensy.exception.TokenConfirmacaoEmailInvalidoException;
import br.com.mantensy.repository.TokenConfirmacaoEmailCandidato;
import br.com.mantensy.repository.TokenConfirmacaoEmailRepository;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class TokenConfirmacaoEmailServiceTests {

	private static final String TOKEN = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
	private static final String HASH = "a".repeat(64);

	@Mock
	private TokenConfirmacaoEmailRepository tokenRepository;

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
		when(usuarioRepository.findByIdParaAtualizacao(1L)).thenReturn(Optional.of(usuario));
		when(geradorToken.gerar()).thenReturn(TOKEN);
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);

		var gerado = service.gerarParaEnvio(1L);

		ArgumentCaptor<TokenConfirmacaoEmail> captor = ArgumentCaptor.forClass(TokenConfirmacaoEmail.class);
		verify(tokenRepository).save(captor.capture());
		assertEquals(HASH, captor.getValue().getTokenHash());
		assertNotEquals(TOKEN, captor.getValue().getTokenHash());
		assertEquals(FinalidadeTokenConfirmacaoEmail.CADASTRO, captor.getValue().getFinalidade());
		assertEquals(TOKEN, gerado.tokenPuro());
		assertEquals(24, gerado.validadeHoras());
	}

	@Test
	void deveConfirmarEmailERevogarOutrosTokensPendentes() {
		Usuario usuario = criarUsuario();
		TokenConfirmacaoEmail token = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		TokenConfirmacaoEmail outroToken = criarToken(11L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		prepararCandidato(token, usuario);
		when(tokenRepository.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
				1L,
				FinalidadeTokenConfirmacaoEmail.CADASTRO)).thenReturn(List.of(outroToken));

		service.confirmar(TOKEN);

		assertTrue(usuario.isEmailEfetivamenteVerificado());
		assertNotNull(token.getDataUtilizacao());
		assertNotNull(outroToken.getDataRevogacao());
	}

	@Test
	void deveRejeitarTokenInexistente() {
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);
		when(tokenRepository.findCandidatoByTokenHash(HASH)).thenReturn(Optional.empty());

		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
	}

	@Test
	void deveRejeitarTokenExpiradoUtilizadoOuRevogado() {
		Usuario usuario = criarUsuario();
		TokenConfirmacaoEmail expirado = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 19, 19, 59));
		prepararCandidato(expirado, usuario);
		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));

		TokenConfirmacaoEmail utilizado = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		utilizado.setDataUtilizacao(LocalDateTime.of(2026, 11, 19, 19, 0));
		prepararCandidato(utilizado, usuario);
		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));

		TokenConfirmacaoEmail revogado = criarToken(10L, usuario, LocalDateTime.of(2026, 11, 20, 20, 0));
		revogado.setDataRevogacao(LocalDateTime.of(2026, 11, 19, 19, 0));
		prepararCandidato(revogado, usuario);
		assertThrows(TokenConfirmacaoEmailInvalidoException.class, () -> service.confirmar(TOKEN));
		assertFalse(Boolean.TRUE.equals(usuario.getEmailVerificado()));
	}

	private void prepararCandidato(TokenConfirmacaoEmail token, Usuario usuario) {
		when(identificadorToken.gerarHash(TOKEN)).thenReturn(HASH);
		when(tokenRepository.findCandidatoByTokenHash(HASH))
				.thenReturn(Optional.of(new TokenConfirmacaoEmailCandidato() {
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
		usuario.setEmailVerificado(false);
		return usuario;
	}

	private TokenConfirmacaoEmail criarToken(Long id, Usuario usuario, LocalDateTime expiracao) {
		TokenConfirmacaoEmail token = new TokenConfirmacaoEmail();
		token.setId(id);
		token.setUsuario(usuario);
		token.setFinalidade(FinalidadeTokenConfirmacaoEmail.CADASTRO);
		token.setDataExpiracao(expiracao);
		return token;
	}
}
