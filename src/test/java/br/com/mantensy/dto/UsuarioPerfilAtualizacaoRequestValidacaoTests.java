package br.com.mantensy.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class UsuarioPerfilAtualizacaoRequestValidacaoTests {

	private static Validator validator;

	@BeforeAll
	static void configurarValidador() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	void deveAceitarNomeValido() {
		UsuarioPerfilAtualizacaoRequest request = criarRequest("Nome Válido");

		assertTrue(validator.validate(request).isEmpty());
	}

	@Test
	void deveAceitarNomeComEspacosExternosParaNormalizacaoNoService() {
		UsuarioPerfilAtualizacaoRequest request = criarRequest("  Nome Válido  ");

		assertTrue(validator.validate(request).isEmpty());
	}

	@Test
	void deveRejeitarNomeComSomenteEspacos() {
		UsuarioPerfilAtualizacaoRequest request = criarRequest("   ");

		assertFalse(validator.validate(request).isEmpty());
	}

	@Test
	void deveRejeitarNomeAcimaDoLimiteDaColuna() {
		UsuarioPerfilAtualizacaoRequest request = criarRequest("a".repeat(256));

		assertFalse(validator.validate(request).isEmpty());
	}

	private UsuarioPerfilAtualizacaoRequest criarRequest(String nome) {
		UsuarioPerfilAtualizacaoRequest request = new UsuarioPerfilAtualizacaoRequest();
		request.setNome(nome);
		return request;
	}
}
