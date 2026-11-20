package br.com.mantensy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.mantensy.service.AlertaService.ResultadoProcessamentoTemporal;

@Component
public class AlertaTemporalScheduler {

	private static final Logger LOGGER = LoggerFactory.getLogger(AlertaTemporalScheduler.class);

	private final AlertaService alertaService;

	public AlertaTemporalScheduler(AlertaService alertaService) {
		this.alertaService = alertaService;
	}

	@Scheduled(cron = "${mantensy.alertas.scheduler.cron:0 0 3 * * *}")
	public void processar() {
		LOGGER.info("Iniciando processamento temporal de alertas.");
		ResultadoProcessamentoTemporal resultado = alertaService.processarAlertasTemporais();
		LOGGER.info(
				"Processamento temporal de alertas concluído: {} itens avaliados e {} eventos gerados.",
				resultado.itensAvaliados(),
				resultado.eventosGerados());
	}
}
