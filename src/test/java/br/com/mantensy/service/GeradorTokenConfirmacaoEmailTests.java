package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GeradorTokenConfirmacaoEmailTests {

	@Test
	void deveGerarTokensUrlSafeComAltaEntropia() {
		GeradorTokenConfirmacaoEmail gerador = new GeradorTokenConfirmacaoEmail();

		String primeiro = gerador.gerar();
		String segundo = gerador.gerar();

		assertEquals(43, primeiro.length());
		assertTrue(primeiro.matches("^[A-Za-z0-9_-]+$"));
		assertNotEquals(primeiro, segundo);
	}

	@Test
	void deveGerarIdentificadorSha256SemConservarTokenPuro() {
		String token = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
		String hash = new IdentificadorTokenConfirmacaoEmail().gerarHash(token);

		assertEquals(64, hash.length());
		assertNotEquals(token, hash);
		assertEquals(hash, new IdentificadorTokenConfirmacaoEmail().gerarHash(token));
	}
}
