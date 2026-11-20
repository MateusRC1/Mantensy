package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class CalculadoraRetryNotificacaoTests {

	@Test
	void deveAplicarEscalonamentoConfiguradoSemLoopImediato() {
		CalculadoraRetryNotificacao calculadora = new CalculadoraRetryNotificacao("60,300,900,3600");

		assertEquals(Duration.ofMinutes(1), calculadora.calcularAtraso(1));
		assertEquals(Duration.ofMinutes(5), calculadora.calcularAtraso(2));
		assertEquals(Duration.ofMinutes(15), calculadora.calcularAtraso(3));
		assertEquals(Duration.ofMinutes(60), calculadora.calcularAtraso(4));
		assertEquals(Duration.ofMinutes(60), calculadora.calcularAtraso(5));
	}
}
