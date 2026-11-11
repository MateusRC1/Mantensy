package br.com.mantensy.dto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import br.com.mantensy.enums.TipoUsuario;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class CadastroPublicoRequestValidacaoTests {

	private static Validator validator;

	@BeforeAll
	static void configurarValidador() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	void deveRejeitarEmailInvalido() {
		CadastroPublicoRequest request = criarProprietarioValido();
		request.setEmail("email-invalido");

		assertCampoInvalido(request, "email");
	}

	@Test
	void deveRejeitarSenhaCurta() {
		CadastroPublicoRequest request = criarProprietarioValido();
		request.setSenha("12345");

		assertCampoInvalido(request, "senha");
	}

	@Test
	void deveRejeitarConfirmacaoAusente() {
		CadastroPublicoRequest request = criarProprietarioValido();
		request.setConfirmacaoSenha(null);

		assertCampoInvalido(request, "confirmacaoSenha");
	}

	@Test
	void deveAceitarProprietarioSemDadosEmpresariais() {
		assertTrue(validator.validate(criarProprietarioValido()).isEmpty());
	}

	@Test
	void deveRejeitarCnpjInvalido() {
		CadastroPublicoRequest request = criarEmpresaValida();
		request.setCnpj("12345678000100");

		assertCampoInvalido(request, "cnpj");
	}

	@Test
	void deveRejeitarRazaoSocialAusente() {
		CadastroPublicoRequest request = criarEmpresaValida();
		request.setRazaoSocial(null);

		assertCampoInvalido(request, "dadosEmpresaValidos");
	}

	@Test
	void deveRejeitarNomeFantasiaAusente() {
		CadastroPublicoRequest request = criarEmpresaValida();
		request.setNomeFantasia(" ");

		assertCampoInvalido(request, "dadosEmpresaValidos");
	}

	@Test
	void deveRejeitarTelefoneAusente() {
		CadastroPublicoRequest request = criarEmpresaValida();
		request.setTelefone(null);

		assertCampoInvalido(request, "dadosEmpresaValidos");
	}

	private void assertCampoInvalido(CadastroPublicoRequest request, String campo) {
		Set<ConstraintViolation<CadastroPublicoRequest>> violacoes = validator.validate(request);
		assertTrue(violacoes.stream().anyMatch(violacao -> violacao.getPropertyPath().toString().equals(campo)));
	}

	private CadastroPublicoRequest criarProprietarioValido() {
		CadastroPublicoRequest request = new CadastroPublicoRequest();
		request.setNome("Usuário");
		request.setEmail("usuario@email.com");
		request.setSenha("senha-segura");
		request.setConfirmacaoSenha("senha-segura");
		request.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		return request;
	}

	private CadastroPublicoRequest criarEmpresaValida() {
		CadastroPublicoRequest request = criarProprietarioValido();
		request.setTipoUsuario(TipoUsuario.EMPRESA);
		request.setRazaoSocial("Mantensy Serviços Ltda");
		request.setNomeFantasia("Mantensy Serviços");
		request.setCnpj("11.222.333/0001-81");
		request.setTelefone("54999999999");
		return request;
	}
}
