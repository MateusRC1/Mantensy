package br.com.mantensy.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class EmpresaAtualizacaoRequestValidacaoTests {

	private static Validator validator;

	@BeforeAll
	static void configurarValidador() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	void deveAceitarDadosEmpresariaisValidosComCnpjMascarado() {
		assertTrue(validator.validate(criarRequest()).isEmpty());
	}

	@Test
	void deveRejeitarCnpjComDigitosVerificadoresInvalidos() {
		EmpresaAtualizacaoRequest request = criarRequest();
		request.setCnpj("11.222.333/0001-80");

		assertFalse(validator.validate(request).isEmpty());
	}

	@Test
	void deveRejeitarCamposObrigatoriosVazios() {
		EmpresaAtualizacaoRequest request = criarRequest();
		request.setRazaoSocial(" ");
		request.setNomeFantasia(null);
		request.setCnpj("");
		request.setTelefone("  ");

		assertEqualsQuatroCamposInvalidos(request);
	}

	private void assertEqualsQuatroCamposInvalidos(EmpresaAtualizacaoRequest request) {
		var campos = validator.validate(request).stream()
				.map(violacao -> violacao.getPropertyPath().toString())
				.collect(java.util.stream.Collectors.toSet());
		assertTrue(campos.contains("razaoSocial"));
		assertTrue(campos.contains("nomeFantasia"));
		assertTrue(campos.contains("cnpj"));
		assertTrue(campos.contains("telefone"));
	}

	private EmpresaAtualizacaoRequest criarRequest() {
		EmpresaAtualizacaoRequest request = new EmpresaAtualizacaoRequest();
		request.setRazaoSocial("Mantensy Serviços Ltda");
		request.setNomeFantasia("Mantensy Serviços");
		request.setCnpj("11.222.333/0001-81");
		request.setTelefone("54999999999");
		return request;
	}
}
