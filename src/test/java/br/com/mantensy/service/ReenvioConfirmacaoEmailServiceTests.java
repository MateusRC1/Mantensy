package br.com.mantensy.service;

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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class ReenvioConfirmacaoEmailServiceTests {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private NotificacaoRepository notificacaoRepository;

	@Mock
	private NotificacaoService notificacaoService;

	private Clock clock;
	private ReenvioConfirmacaoEmailService service;

	@BeforeEach
	void configurar() {
		clock = Clock.fixed(Instant.parse("2026-11-20T20:00:00Z"), ZoneOffset.UTC);
		service = new ReenvioConfirmacaoEmailService(
				usuarioRepository,
				notificacaoRepository,
				notificacaoService,
				clock,
				60);
	}

	@Test
	void pendenteDeveCriarNovaNotificacaoComEmailNormalizado() {
		Usuario usuario = criarUsuario(false);
		when(usuarioRepository.findByEmailParaAtualizacao("usuario@email.com"))
				.thenReturn(Optional.of(usuario));

		service.solicitar(" Usuario@Email.COM ");

		verify(notificacaoService).registrarReenvioConfirmacaoCadastro(usuario);
	}

	@Test
	void usuarioConfirmadoLegadoOuInexistenteNaoDeveCriarNotificacao() {
		Usuario confirmado = criarUsuario(true);
		Usuario legado = criarUsuario(null);
		Usuario inativo = criarUsuario(false);
		inativo.setAtivo(false);
		when(usuarioRepository.findByEmailParaAtualizacao("confirmado@email.com"))
				.thenReturn(Optional.of(confirmado));
		when(usuarioRepository.findByEmailParaAtualizacao("legado@email.com"))
				.thenReturn(Optional.of(legado));
		when(usuarioRepository.findByEmailParaAtualizacao("inexistente@email.com"))
				.thenReturn(Optional.empty());
		when(usuarioRepository.findByEmailParaAtualizacao("inativo@email.com"))
				.thenReturn(Optional.of(inativo));

		service.solicitar("confirmado@email.com");
		service.solicitar("legado@email.com");
		service.solicitar("inexistente@email.com");
		service.solicitar("inativo@email.com");

		verify(notificacaoService, never()).registrarReenvioConfirmacaoCadastro(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void intervaloMinimoDeveImpedirSpam() {
		Usuario usuario = criarUsuario(false);
		Notificacao recente = new Notificacao();
		recente.setDataCriacao(LocalDateTime.of(2026, 11, 20, 19, 59, 30));
		when(usuarioRepository.findByEmailParaAtualizacao("usuario@email.com"))
				.thenReturn(Optional.of(usuario));
		when(notificacaoRepository
				.findFirstByUsuarioDestinatarioIdAndEventoAndCanalOrderByDataCriacaoDescIdDesc(
						1L,
						EventoNotificacao.CONFIRMACAO_CADASTRO,
						CanalNotificacao.EMAIL)).thenReturn(Optional.of(recente));

		service.solicitar("usuario@email.com");

		verify(notificacaoService, never()).registrarReenvioConfirmacaoCadastro(usuario);
	}

	@Test
	void devePermitirNovoReenvioAposIntervalo() {
		Usuario usuario = criarUsuario(false);
		Notificacao antiga = new Notificacao();
		antiga.setDataCriacao(LocalDateTime.of(2026, 11, 20, 19, 58, 59));
		when(usuarioRepository.findByEmailParaAtualizacao("usuario@email.com"))
				.thenReturn(Optional.of(usuario));
		when(notificacaoRepository
				.findFirstByUsuarioDestinatarioIdAndEventoAndCanalOrderByDataCriacaoDescIdDesc(
						1L,
						EventoNotificacao.CONFIRMACAO_CADASTRO,
						CanalNotificacao.EMAIL)).thenReturn(Optional.of(antiga));

		service.solicitar("usuario@email.com");

		verify(notificacaoService).registrarReenvioConfirmacaoCadastro(usuario);
	}

	private Usuario criarUsuario(Boolean emailVerificado) {
		Usuario usuario = new Usuario();
		usuario.setId(1L);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(emailVerificado);
		return usuario;
	}
}
