package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceTests {

	@Mock
	private NotificacaoRepository notificacaoRepository;

	@Test
	void deveRegistrarConfirmacaoPendenteComChaveIdempotenteVersionada() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-19T20:00:00Z"), ZoneOffset.UTC);
		NotificacaoService service = new NotificacaoService(notificacaoRepository, clock);
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		usuario.setEmail("usuario@email.com");
		when(notificacaoRepository.save(org.mockito.ArgumentMatchers.any()))
				.thenAnswer(invocacao -> invocacao.getArgument(0));

		Notificacao notificacao = service.registrarConfirmacaoCadastro(usuario);

		assertEquals(usuario, notificacao.getUsuarioDestinatario());
		assertEquals(EventoNotificacao.CONFIRMACAO_CADASTRO, notificacao.getEvento());
		assertEquals(CanalNotificacao.EMAIL, notificacao.getCanal());
		assertEquals(StatusNotificacao.PENDENTE, notificacao.getStatus());
		assertEquals(0, notificacao.getTentativas());
		assertEquals("CONFIRMACAO_CADASTRO:15:EMAIL:1", notificacao.getChaveIdempotencia());
		assertEquals("usuario@email.com", notificacao.getDestino());
		assertNull(notificacao.getDataProximaTentativa());
		verify(notificacaoRepository).save(notificacao);
	}

	@Test
	void deveVersionarReenvioEAlteracaoSemReutilizarChave() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-20T20:00:00Z"), ZoneOffset.UTC);
		NotificacaoService service = new NotificacaoService(notificacaoRepository, clock);
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		usuario.setEmail("usuario@email.com");
		when(notificacaoRepository.countByUsuarioDestinatarioIdAndEventoAndCanal(
				15L,
				EventoNotificacao.CONFIRMACAO_CADASTRO,
				CanalNotificacao.EMAIL)).thenReturn(1L);
		when(notificacaoRepository.save(org.mockito.ArgumentMatchers.any()))
				.thenAnswer(invocacao -> invocacao.getArgument(0));

		Notificacao reenvio = service.registrarReenvioConfirmacaoCadastro(usuario);
		Notificacao alteracao = service.registrarConfirmacaoAlteracaoEmail(usuario, "novo@email.com");

		assertEquals("CONFIRMACAO_CADASTRO:15:EMAIL:2", reenvio.getChaveIdempotencia());
		assertEquals(EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL, alteracao.getEvento());
		assertEquals("CONFIRMACAO_ALTERACAO_EMAIL:15:EMAIL:1", alteracao.getChaveIdempotencia());
		assertEquals("novo@email.com", alteracao.getDestino());
	}

	@Test
	void deveRegistrarAlertaComChaveDeterministicaERelacionamento() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-20T20:00:00Z"), ZoneOffset.UTC);
		NotificacaoService service = new NotificacaoService(notificacaoRepository, clock);
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		Alerta alerta = new Alerta();
		alerta.setId(42L);
		when(notificacaoRepository.save(org.mockito.ArgumentMatchers.any()))
				.thenAnswer(invocacao -> invocacao.getArgument(0));

		Notificacao notificacao = service.registrarAlerta(
				usuario,
				alerta,
				EventoNotificacao.ALERTA_PROXIMO);

		assertEquals("ALERTA:42:ALERTA_PROXIMO:EMAIL", notificacao.getChaveIdempotencia());
		assertEquals(alerta, notificacao.getAlerta());
		assertEquals(usuario, notificacao.getUsuarioDestinatario());
		assertNull(notificacao.getDestino());
	}
}
