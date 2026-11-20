package br.com.mantensy.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class AlteracaoEmailRequestValidacaoTests {

	private static Validator validator;

	@BeforeAll
	static void configurarValidador() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	void deveRejeitarEmailInvalido() {
		AlteracaoEmailRequest request = criarRequest("email-invalido", "senha-atual");

		assertFalse(validator.validate(request).isEmpty());
	}

	@Test
	void deveRejeitarSenhaAtualAusente() {
		AlteracaoEmailRequest request = criarRequest("novo@email.com", " ");

		assertFalse(validator.validate(request).isEmpty());
	}

	@Test
	void deveNormalizarEmailValido() {
		AlteracaoEmailRequest request = criarRequest(" Novo@Email.COM ", "senha-atual");

		assertTrue(validator.validate(request).isEmpty());
		assertEquals("novo@email.com", request.getNovoEmail());
	}

	private AlteracaoEmailRequest criarRequest(String email, String senha) {
		AlteracaoEmailRequest request = new AlteracaoEmailRequest();
		request.setNovoEmail(email);
		request.setSenhaAtual(senha);
		return request;
	}
}
