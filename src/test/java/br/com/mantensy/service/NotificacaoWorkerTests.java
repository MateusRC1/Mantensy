package br.com.mantensy.service;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

@ExtendWith(MockitoExtension.class)
class NotificacaoWorkerTests {

	@Mock
	private NotificacaoProcessamentoService processamentoService;
	@Mock
	private ProcessadorNotificacao processador;

	private NotificacaoWorker worker;

	@BeforeEach
	void configurar() {
		worker = new NotificacaoWorker(processamentoService, List.of(processador));
		when(processador.suporta(CanalNotificacao.EMAIL)).thenReturn(true);
	}

	@Test
	void dezAlertasDevemGerarUmaChamadaAoProcessador() {
		LoteNotificacao lote = criarLote(1L, 10);
		when(processamentoService.reservarLotes()).thenReturn(List.of(lote));

		worker.processarPendentes();

		verify(processador, times(1)).processar(lote);
		verify(processamentoService).registrarSucesso(lote.idsNotificacoes());
		verify(processamentoService, never()).registrarFalhaTemporaria(
				org.mockito.ArgumentMatchers.anyList(),
				org.mockito.ArgumentMatchers.any());
	}

	@Test
	void doisUsuariosDevemProduzirDuasEntregas() {
		LoteNotificacao primeiro = criarLote(1L, 5);
		LoteNotificacao segundo = criarLote(2L, 5);
		when(processamentoService.reservarLotes()).thenReturn(List.of(primeiro, segundo));

		worker.processarPendentes();

		verify(processador).processar(primeiro);
		verify(processador).processar(segundo);
		verify(processamentoService).registrarSucesso(primeiro.idsNotificacoes());
		verify(processamentoService).registrarSucesso(segundo.idsNotificacoes());
	}

	@Test
	void falhaTemporariaDeveEnviarTodoLoteParaRetry() {
		LoteNotificacao lote = criarLote(1L, 10);
		when(processamentoService.reservarLotes()).thenReturn(List.of(lote));
		doThrow(new IllegalStateException("detalhe sensível")).when(processador).processar(lote);

		worker.processarPendentes();

		verify(processamentoService).registrarFalhaTemporaria(
				eq(lote.idsNotificacoes()),
				eq("Falha temporária ao processar a notificação."));
		verify(processamentoService, never()).registrarSucesso(lote.idsNotificacoes());
	}

	@Test
	void falhaPermanenteDeveMarcarTodoLote() {
		LoteNotificacao lote = criarLote(1L, 3);
		when(processamentoService.reservarLotes()).thenReturn(List.of(lote));
		doThrow(new FalhaPermanenteNotificacaoException("canal desabilitado"))
				.when(processador).processar(lote);

		worker.processarPendentes();

		verify(processamentoService).registrarFalhaPermanente(
				eq(lote.idsNotificacoes()),
				eq("Não foi possível processar a notificação."));
		verify(processamentoService, never()).registrarSucesso(lote.idsNotificacoes());
	}

	@Test
	void retryDoLoteDeveRealizarUmaNovaChamadaUnicaEFinalizarComSucesso() {
		LoteNotificacao lote = criarLote(1L, 10);
		when(processamentoService.reservarLotes()).thenReturn(List.of(lote), List.of(lote));
		doThrow(new IllegalStateException("SMTP indisponível"))
				.doNothing()
				.when(processador).processar(lote);

		worker.processarPendentes();
		worker.processarPendentes();

		verify(processador, times(2)).processar(lote);
		verify(processamentoService).registrarFalhaTemporaria(
				lote.idsNotificacoes(),
				"Falha temporária ao processar a notificação.");
		verify(processamentoService).registrarSucesso(lote.idsNotificacoes());
	}

	@Test
	void alertaCriadoDuranteEnvioDeveFicarParaProximoLote() {
		LoteNotificacao loteInicial = criarLote(1L, 3);
		LoteNotificacao proximoLote = criarLote(1L, 1);
		when(processamentoService.reservarLotes())
				.thenReturn(List.of(loteInicial), List.of(proximoLote));

		worker.processarPendentes();
		worker.processarPendentes();

		verify(processador).processar(loteInicial);
		verify(processador).processar(proximoLote);
	}

	private LoteNotificacao criarLote(Long usuarioId, int quantidade) {
		Usuario usuario = new Usuario();
		usuario.setId(usuarioId);
		List<Notificacao> notificacoes = new ArrayList<>();
		for (int indice = 0; indice < quantidade; indice++) {
			Notificacao notificacao = new Notificacao();
			notificacao.setId(usuarioId * 100 + indice);
			notificacao.setUsuarioDestinatario(usuario);
			notificacao.setCanal(CanalNotificacao.EMAIL);
			notificacao.setEvento(indice % 2 == 0
					? EventoNotificacao.ALERTA_PROXIMO
					: EventoNotificacao.ALERTA_VENCIDO);
			notificacoes.add(notificacao);
		}
		return new LoteNotificacao(usuario, CanalNotificacao.EMAIL, notificacoes);
	}
}
