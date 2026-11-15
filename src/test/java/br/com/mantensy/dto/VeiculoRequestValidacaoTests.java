package br.com.mantensy.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Year;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import br.com.mantensy.enums.TipoCombustivel;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class VeiculoRequestValidacaoTests {

	private static Validator validator;

	@BeforeAll
	static void configurarValidador() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	void deveAceitarAtualizacaoValidaComPlacaAntigaOuMercosul() {
		VeiculoAtualizacaoRequest request = criarAtualizacaoValida();
		assertTrue(validator.validate(request).isEmpty());

		request.setPlaca("ABC-1234");
		assertTrue(validator.validate(request).isEmpty());

		request.setPlaca("abc-1d23");
		assertTrue(validator.validate(request).isEmpty());
	}

	@Test
	void devePermitirAnoNuloNaAtualizacaoENoCadastro() {
		VeiculoAtualizacaoRequest atualizacao = criarAtualizacaoValida();
		atualizacao.setAno(null);
		assertTrue(validator.validate(atualizacao).isEmpty());

		VeiculoCadastroRequest cadastro = criarCadastroValido();
		cadastro.setAno(null);
		assertTrue(validator.validate(cadastro).isEmpty());
	}

	@Test
	void deveAplicarLimitesDinamicosDoAnoNaAtualizacaoENoCadastro() {
		int anoMaximo = Year.now().getValue() + 1;
		VeiculoAtualizacaoRequest atualizacao = criarAtualizacaoValida();
		atualizacao.setAno(1886);
		assertTrue(validator.validate(atualizacao).isEmpty());
		atualizacao.setAno(anoMaximo);
		assertTrue(validator.validate(atualizacao).isEmpty());
		atualizacao.setAno(1885);
		assertFalse(validator.validate(atualizacao).isEmpty());
		atualizacao.setAno(anoMaximo + 1);
		assertFalse(validator.validate(atualizacao).isEmpty());

		VeiculoCadastroRequest cadastro = criarCadastroValido();
		cadastro.setAno(1885);
		assertFalse(validator.validate(cadastro).isEmpty());
		cadastro.setAno(anoMaximo + 1);
		assertFalse(validator.validate(cadastro).isEmpty());
	}

	@Test
	void deveRejeitarPlacaComCaracteresInvalidosMesmoQuePudesseSerLimpa() {
		VeiculoAtualizacaoRequest request = criarAtualizacaoValida();
		request.setPlaca("ABC/1D23");

		assertTrue(camposInvalidos(request).contains("placa"));
	}

	@Test
	void deveRejeitarMarcaEModeloVaziosOuSomenteComEspacos() {
		VeiculoAtualizacaoRequest request = criarAtualizacaoValida();
		request.setMarca("   ");
		request.setModelo("");

		Set<String> campos = camposInvalidos(request);
		assertTrue(campos.contains("marca"));
		assertTrue(campos.contains("modelo"));
	}

	@Test
	void deveRejeitarMarcaEModeloAcimaDoTamanhoDaColuna() {
		VeiculoAtualizacaoRequest request = criarAtualizacaoValida();
		request.setMarca("M".repeat(256));
		request.setModelo("M".repeat(256));

		Set<String> campos = camposInvalidos(request);
		assertTrue(campos.contains("marca"));
		assertTrue(campos.contains("modelo"));
	}

	@Test
	void deveExigirTipoCombustivelNoCadastroENaAtualizacao() {
		VeiculoCadastroRequest cadastro = criarCadastroValido();
		cadastro.setTipoCombustivel(null);
		assertTrue(validator.validate(cadastro).stream()
				.anyMatch(violacao -> violacao.getPropertyPath().toString().equals("tipoCombustivel")));

		VeiculoAtualizacaoRequest atualizacao = criarAtualizacaoValida();
		atualizacao.setTipoCombustivel(null);
		assertTrue(validator.validate(atualizacao).stream()
				.anyMatch(violacao -> violacao.getPropertyPath().toString().equals("tipoCombustivel")));
	}

	private Set<String> camposInvalidos(VeiculoAtualizacaoRequest request) {
		return validator.validate(request).stream()
				.map(ConstraintViolation::getPropertyPath)
				.map(Object::toString)
				.collect(Collectors.toSet());
	}

	private VeiculoAtualizacaoRequest criarAtualizacaoValida() {
		VeiculoAtualizacaoRequest request = new VeiculoAtualizacaoRequest();
		request.setMarca("Honda");
		request.setModelo("Civic");
		request.setPlaca("ABC1D23");
		request.setAno(2022);
		request.setTipoCombustivel(TipoCombustivel.FLEX);
		return request;
	}

	private VeiculoCadastroRequest criarCadastroValido() {
		VeiculoCadastroRequest request = new VeiculoCadastroRequest();
		request.setMarca("Honda");
		request.setModelo("Civic");
		request.setPlaca("ABC1D23");
		request.setAno(2022);
		request.setTipoCombustivel(TipoCombustivel.FLEX);
		request.setQuilometragemAtual(1000);
		return request;
	}
}
