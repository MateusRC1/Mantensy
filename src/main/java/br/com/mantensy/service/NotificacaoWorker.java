package br.com.mantensy.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;
import br.com.mantensy.exception.FalhaTelegramException;

@Component
@ConditionalOnProperty(
		prefix = "mantensy.notificacoes.worker",
		name = "habilitado",
		havingValue = "true",
		matchIfMissing = true)
public class NotificacaoWorker {

	private static final Logger LOGGER = LoggerFactory.getLogger(NotificacaoWorker.class);
	private static final String ERRO_TEMPORARIO = "Falha temporária ao processar a notificação.";
	private static final String ERRO_PERMANENTE = "Não foi possível processar a notificação.";

	private final NotificacaoProcessamentoService processamentoService;
	private final List<ProcessadorNotificacao> processadores;

	public NotificacaoWorker(
			NotificacaoProcessamentoService processamentoService,
			List<ProcessadorNotificacao> processadores) {
		this.processamentoService = processamentoService;
		this.processadores = processadores;
	}

	@Scheduled(fixedDelayString = "${mantensy.notificacoes.worker.intervalo-ms:5000}")
	public void processarPendentes() {
		processamentoService.recuperarProcessamentosInterrompidos();
		processamentoService.reservarLotes().forEach(this::processarLote);
	}

	private void processarLote(LoteNotificacao lote) {
		List<Long> notificacaoIds = lote.idsNotificacoes();
		try {
			ProcessadorNotificacao processador = processadores.stream()
					.filter(candidato -> candidato.suporta(lote.canal()))
					.findFirst()
					.orElseThrow(() -> new FalhaPermanenteNotificacaoException(
							"Canal de notificação sem processador."));
			processador.processar(lote);
			processamentoService.registrarSucesso(notificacaoIds);
		}
		catch (FalhaPermanenteNotificacaoException exception) {
			LOGGER.warn(
					"Falha permanente no lote de {} notificações ({})",
					notificacaoIds.size(),
					exception.getClass().getSimpleName());
			processamentoService.registrarFalhaPermanente(notificacaoIds, ERRO_PERMANENTE);
		}
		catch (FalhaTelegramException exception) {
			LOGGER.warn("Falha temporária no lote Telegram de {} notificações.", notificacaoIds.size());
			processamentoService.registrarFalhaTemporaria(
					notificacaoIds,
					ERRO_TEMPORARIO,
					exception.getRetryAfter());
		}
		catch (Exception exception) {
			LOGGER.warn(
					"Falha temporária no lote de {} notificações ({})",
					notificacaoIds.size(),
					exception.getClass().getSimpleName());
			processamentoService.registrarFalhaTemporaria(notificacaoIds, ERRO_TEMPORARIO);
		}
	}
}
