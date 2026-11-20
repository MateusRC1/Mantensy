package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;

@ExtendWith(MockitoExtension.class)
class NotificacaoProcessamentoServiceTests {

	@Mock
	private NotificacaoRepository notificacaoRepository;

	@Mock
	private CalculadoraRetryNotificacao calculadoraRetry;

	private Clock clock;
	private NotificacaoProcessamentoService service;

	@BeforeEach
	void configurar() {
		clock = Clock.fixed(Instant.parse("2026-11-19T20:00:00Z"), ZoneOffset.UTC);
		service = new NotificacaoProcessamentoService(
				notificacaoRepository,
				calculadoraRetry,
				clock,
				10,
				5,
				300_000);
	}

	@Test
	void deveReservarLoteIncrementandoTentativa() {
		Notificacao notificacao = criarNotificacao(StatusNotificacao.PENDENTE, 0);
		when(notificacaoRepository.findProntasParaProcessamento(
				org.mockito.ArgumentMatchers.eq(StatusNotificacao.PENDENTE),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any())).thenReturn(List.of(notificacao));

		List<Notificacao> reservadas = service.reservarLote();

		assertEquals(List.of(notificacao), reservadas);
		assertEquals(StatusNotificacao.PROCESSANDO, notificacao.getStatus());
		assertEquals(1, notificacao.getTentativas());
		assertNotNull(notificacao.getDataProcessamento());
		assertNotNull(notificacao.getDataUltimaTentativa());
	}

	@Test
	void deveRetornarPendenteComProximaTentativaAposFalhaTemporaria() {
		Notificacao notificacao = criarNotificacao(StatusNotificacao.PROCESSANDO, 1);
		when(notificacaoRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(notificacao));
		when(calculadoraRetry.calcularAtraso(1)).thenReturn(Duration.ofMinutes(1));

		service.registrarFalhaTemporaria(10L, "Falha temporária ao conectar ao SMTP.");

		assertEquals(StatusNotificacao.PENDENTE, notificacao.getStatus());
		assertEquals(LocalDateTime.of(2026, 11, 19, 20, 1), notificacao.getDataProximaTentativa());
		assertEquals("Falha temporária ao conectar ao SMTP.", notificacao.getUltimoErro());
	}

	@Test
	void deveMarcarFalhaAoAtingirLimiteDeTentativas() {
		Notificacao notificacao = criarNotificacao(StatusNotificacao.PROCESSANDO, 5);
		when(notificacaoRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(notificacao));

		service.registrarFalhaTemporaria(10L, "Falha temporária.");

		assertEquals(StatusNotificacao.FALHA, notificacao.getStatus());
		assertNull(notificacao.getDataProximaTentativa());
	}

	@Test
	void deveMarcarEnviadaSomenteAposSucesso() {
		Notificacao notificacao = criarNotificacao(StatusNotificacao.PROCESSANDO, 1);
		when(notificacaoRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(notificacao));

		service.registrarSucesso(10L);

		assertEquals(StatusNotificacao.ENVIADA, notificacao.getStatus());
		assertNotNull(notificacao.getDataEnvio());
		assertNull(notificacao.getUltimoErro());
	}

	private Notificacao criarNotificacao(StatusNotificacao status, int tentativas) {
		Notificacao notificacao = new Notificacao();
		notificacao.setId(10L);
		notificacao.setStatus(status);
		notificacao.setTentativas(tentativas);
		return notificacao;
	}
}
