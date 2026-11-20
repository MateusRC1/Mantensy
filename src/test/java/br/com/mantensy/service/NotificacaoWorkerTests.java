package br.com.mantensy.service;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

@ExtendWith(MockitoExtension.class)
class NotificacaoWorkerTests {

	@Mock
	private NotificacaoProcessamentoService processamentoService;

	@Mock
	private ProcessadorNotificacao processador;

	private NotificacaoWorker worker;
	private Notificacao notificacao;

	@BeforeEach
	void configurar() {
		worker = new NotificacaoWorker(processamentoService, List.of(processador));
		notificacao = new Notificacao();
		notificacao.setId(10L);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		when(processador.suporta(CanalNotificacao.EMAIL)).thenReturn(true);
	}

	@Test
	void deveReservarProcessarEFinalizarComSucessoUmaUnicaVez() {
		when(processamentoService.reservarLote()).thenReturn(List.of(notificacao));
		worker.processarPendentes();
		when(processamentoService.reservarLote()).thenReturn(List.of());
		worker.processarPendentes();

		verify(processador, times(1)).processar(notificacao);
		verify(processamentoService).registrarSucesso(10L);
		verify(processamentoService, never()).registrarFalhaTemporaria(
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any());
	}

	@Test
	void deveRegistrarRetrySemPropagarFalhaDoProcessador() {
		when(processamentoService.reservarLote()).thenReturn(List.of(notificacao));
		doThrow(new IllegalStateException("detalhe sensível"))
				.when(processador).processar(notificacao);

		worker.processarPendentes();

		verify(processamentoService).registrarFalhaTemporaria(
				org.mockito.ArgumentMatchers.eq(10L),
				org.mockito.ArgumentMatchers.eq("Falha temporária ao processar a notificação."));
		verify(processamentoService, never()).registrarSucesso(10L);
	}

	@Test
	void deveRegistrarFalhaDefinitivaSemRetry() {
		when(processamentoService.reservarLote()).thenReturn(List.of(notificacao));
		doThrow(new FalhaPermanenteNotificacaoException("canal desabilitado"))
				.when(processador).processar(notificacao);

		worker.processarPendentes();

		verify(processamentoService).registrarFalhaPermanente(
				org.mockito.ArgumentMatchers.eq(10L),
				org.mockito.ArgumentMatchers.eq("Não foi possível processar a notificação."));
		verify(processamentoService, never()).registrarSucesso(10L);
	}
}
