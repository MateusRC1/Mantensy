package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class GeradorCodigoAutorizacaoTests {

	@Test
	void deveGerarCodigosNoFormatoEsperadoESemRepeticaoNaAmostra() {
		GeradorCodigoAutorizacao gerador = new GeradorCodigoAutorizacao();
		Set<String> codigos = new HashSet<>();

		for (int indice = 0; indice < 100; indice++) {
			String codigo = gerador.gerar();
			assertTrue(codigo.matches("[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{8}"));
			codigos.add(codigo);
		}

		assertEquals(100, codigos.size());
	}
}
