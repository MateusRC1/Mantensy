package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import br.com.mantensy.entity.IntegracaoTelegram;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.IntegracaoTelegramRepository;
import java.util.List;
import java.util.Optional;
import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceTests {

	@Mock
	private NotificacaoRepository notificacaoRepository;
	@Mock
	private IntegracaoTelegramRepository integracaoTelegramRepository;

	@Test
	void deveRegistrarConfirmacaoPendenteComChaveIdempotenteVersionada() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-19T20:00:00Z"), ZoneOffset.UTC);
		NotificacaoService service = new NotificacaoService(
				notificacaoRepository, integracaoTelegramRepository, clock);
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
		NotificacaoService service = new NotificacaoService(
				notificacaoRepository, integracaoTelegramRepository, clock);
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
		NotificacaoService service = new NotificacaoService(
				notificacaoRepository, integracaoTelegramRepository, clock);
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

	@Test
	void deveRegistrarEmailETelegramComChavesIndependentesQuandoIntegracaoAtiva() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-20T20:00:00Z"), ZoneOffset.UTC);
		NotificacaoService service = new NotificacaoService(
				notificacaoRepository, integracaoTelegramRepository, clock);
		Usuario usuario = new Usuario();
		usuario.setId(15L);
		usuario.setAtivo(true);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		Alerta alerta = new Alerta();
		alerta.setId(42L);
		IntegracaoTelegram integracao = new IntegracaoTelegram();
		integracao.setUsuario(usuario);
		integracao.setChatId("998877");
		integracao.setAtivo(true);
		when(integracaoTelegramRepository.findByUsuarioIdAndAtivoTrue(15L))
				.thenReturn(Optional.of(integracao));
		when(notificacaoRepository.save(org.mockito.ArgumentMatchers.any()))
				.thenAnswer(invocacao -> invocacao.getArgument(0));

		service.registrarAlerta(usuario, alerta, EventoNotificacao.ALERTA_VENCIDO);

		ArgumentCaptor<Notificacao> captor = ArgumentCaptor.forClass(Notificacao.class);
		verify(notificacaoRepository, org.mockito.Mockito.times(2)).save(captor.capture());
		List<Notificacao> salvas = captor.getAllValues();
		assertTrue(salvas.stream().anyMatch(n ->
				"ALERTA:42:ALERTA_VENCIDO:EMAIL".equals(n.getChaveIdempotencia())));
		assertTrue(salvas.stream().anyMatch(n ->
				"ALERTA:42:ALERTA_VENCIDO:TELEGRAM".equals(n.getChaveIdempotencia())
						&& "998877".equals(n.getDestino())));
	}
}
