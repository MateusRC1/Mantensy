package br.com.mantensy.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ReenvioConfirmacaoEmailRequestValidacaoTests {

	private static Validator validator;

	@BeforeAll
	static void configurarValidador() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	void deveRejeitarEmailInvalido() {
		ReenvioConfirmacaoEmailRequest request = new ReenvioConfirmacaoEmailRequest();
		request.setEmail("email-invalido");

		assertFalse(validator.validate(request).isEmpty());
	}

	@Test
	void deveNormalizarEmailValido() {
		ReenvioConfirmacaoEmailRequest request = new ReenvioConfirmacaoEmailRequest();
		request.setEmail(" Usuario@Email.COM ");

		assertTrue(validator.validate(request).isEmpty());
		assertEquals("usuario@email.com", request.getEmail());
	}
}
