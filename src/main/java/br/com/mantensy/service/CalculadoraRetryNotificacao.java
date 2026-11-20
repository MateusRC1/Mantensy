package br.com.mantensy.service;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CalculadoraRetryNotificacao {

	private final List<Long> atrasosSegundos;

	public CalculadoraRetryNotificacao(
			@Value("${mantensy.notificacoes.worker.retry-atrasos-segundos:60,300,900,3600}")
			String atrasosConfigurados) {
		this.atrasosSegundos = Arrays.stream(atrasosConfigurados.split(","))
				.map(String::trim)
				.filter(valor -> !valor.isBlank())
				.map(Long::valueOf)
				.toList();
		if (atrasosSegundos.isEmpty() || atrasosSegundos.stream().anyMatch(atraso -> atraso <= 0)) {
			throw new IllegalStateException("Os atrasos de retry devem conter valores positivos.");
		}
	}

	public Duration calcularAtraso(int tentativasRealizadas) {
		int indice = Math.max(0, Math.min(tentativasRealizadas - 1, atrasosSegundos.size() - 1));
		return Duration.ofSeconds(atrasosSegundos.get(indice));
	}
}
