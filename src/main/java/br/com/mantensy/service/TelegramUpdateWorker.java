package br.com.mantensy.service;

import java.util.Comparator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.mantensy.exception.FalhaTelegramException;

@Component
@ConditionalOnProperty(prefix = "mantensy.telegram", name = "enabled", havingValue = "true")
public class TelegramUpdateWorker {

	private static final Logger LOGGER = LoggerFactory.getLogger(TelegramUpdateWorker.class);
	private final TelegramClient telegramClient;
	private final TelegramComandoService comandoService;
	private final EstadoPollingTelegramService estadoService;
	private final int timeoutSegundos;
	private final int limiteUpdates;

	public TelegramUpdateWorker(
			TelegramClient telegramClient,
			TelegramComandoService comandoService,
			EstadoPollingTelegramService estadoService,
			@Value("${mantensy.telegram.polling.timeout-seconds:25}") int timeoutSegundos,
			@Value("${mantensy.telegram.polling.limit:50}") int limiteUpdates) {
		if (timeoutSegundos < 0 || limiteUpdates <= 0 || limiteUpdates > 100) {
			throw new IllegalStateException("As configurações de polling do Telegram são inválidas.");
		}
		this.telegramClient = telegramClient;
		this.comandoService = comandoService;
		this.estadoService = estadoService;
		this.timeoutSegundos = timeoutSegundos;
		this.limiteUpdates = limiteUpdates;
	}

	@Scheduled(
			fixedDelayString = "${mantensy.telegram.polling.interval-ms:1000}",
			scheduler = "telegramPollingTaskScheduler")
	public void consultarAtualizacoes() {
		long offset = estadoService.proximoOffset();
		try {
			telegramClient.buscarAtualizacoes(offset, timeoutSegundos, limiteUpdates).stream()
					.filter(update -> update.updateId() != null && update.updateId() >= offset)
					.sorted(Comparator.comparing(TelegramUpdate::updateId))
					.forEach(this::tratarEAvancar);
		}
		catch (FalhaTelegramException exception) {
			LOGGER.warn("Falha sanitizada no polling do Telegram ({}).", exception.getTipo());
		}
		catch (Exception exception) {
			LOGGER.warn("Falha inesperada sanitizada no polling do Telegram ({}).",
					exception.getClass().getSimpleName());
		}
	}

	private void tratarEAvancar(TelegramUpdate update) {
		comandoService.tratar(update);
		estadoService.avancarAte(update.updateId());
		LOGGER.debug("Update Telegram {} tratado.", update.updateId());
	}
}
