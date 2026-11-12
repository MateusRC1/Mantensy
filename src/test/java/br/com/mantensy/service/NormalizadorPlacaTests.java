package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import br.com.mantensy.exception.PlacaInvalidaException;

class NormalizadorPlacaTests {

	@Test
	void deveNormalizarPlacasAntigaEMercosul() {
		assertEquals("ABC1234", NormalizadorPlaca.normalizar(" abc-1234 "));
		assertEquals("ABC1D23", NormalizadorPlaca.normalizar("abc-1d23"));
	}

	@Test
	void deveRejeitarCaracteresInvalidosAntesDeNormalizar() {
		assertThrows(PlacaInvalidaException.class, () -> NormalizadorPlaca.normalizar("ABC/1D23"));
		assertThrows(PlacaInvalidaException.class, () -> NormalizadorPlaca.normalizar("ABC 1D23"));
	}
}
