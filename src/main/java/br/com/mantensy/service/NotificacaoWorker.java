package br.com.mantensy.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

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
		processamentoService.reservarLote().forEach(this::processarNotificacao);
	}

	private void processarNotificacao(Notificacao notificacao) {
		try {
			ProcessadorNotificacao processador = processadores.stream()
					.filter(candidato -> candidato.suporta(notificacao.getCanal()))
					.findFirst()
					.orElseThrow(() -> new FalhaPermanenteNotificacaoException(
							"Canal de notificação sem processador."));
			processador.processar(notificacao);
			processamentoService.registrarSucesso(notificacao.getId());
		}
		catch (FalhaPermanenteNotificacaoException exception) {
			LOGGER.warn(
					"Falha permanente na notificação {} ({})",
					notificacao.getId(),
					exception.getClass().getSimpleName());
			processamentoService.registrarFalhaPermanente(notificacao.getId(), ERRO_PERMANENTE);
		}
		catch (Exception exception) {
			LOGGER.warn(
					"Falha temporária na notificação {} ({})",
					notificacao.getId(),
					exception.getClass().getSimpleName());
			processamentoService.registrarFalhaTemporaria(notificacao.getId(), ERRO_TEMPORARIO);
		}
	}
}
