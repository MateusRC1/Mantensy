package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class IdentificadorCodigoAutorizacaoTests {

	@Test
	void deveGerarMesmoIdentificadorParaVariacoesNormalizadasDoCodigo() {
		IdentificadorCodigoAutorizacao identificador =
				new IdentificadorCodigoAutorizacao("segredo-exclusivo-para-o-teste");

		String esperado = identificador.gerar("K7M4P2XR");

		assertEquals(esperado, identificador.gerar("k7m4p2xr"));
		assertEquals(esperado, identificador.gerar(" K7M4P2XR "));
		assertEquals(64, esperado.length());
		assertNotEquals("K7M4P2XR", esperado);
	}

	@Test
	void deveExigirSegredoProprioConfigurado() {
		assertThrows(IllegalStateException.class, () -> new IdentificadorCodigoAutorizacao(" "));
	}
}
