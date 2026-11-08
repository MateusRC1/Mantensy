package br.com.mantensy.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.service.IdentificadorCodigoAutorizacao;

@SpringBootTest(properties = {
		"mantensy.jwt.secret=segredo-exclusivo-para-testes-0123456789",
		"mantensy.autorizacao-oficina.codigo-secret=segredo-exclusivo-para-testes-autorizacao"
})
@Transactional
class AutorizacaoOficinaRepositoryTests {

	@Autowired
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private VeiculoRepository veiculoRepository;

	@Autowired
	private IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao;

	@Test
	void devePermitirSomenteUmInsertParaMesmoIdentificador() {
		Usuario proprietario = persistirProprietario();
		Veiculo veiculo = persistirVeiculo();

		String codigoPuro = "K7M4P2XR";
		String codigoHash = "$2a$04$2I4jGcKEwRhV7FlZVb7aIe0yLFbTEnFrg1M7DeiO4Yg3FB0jPLzAq";
		String codigoIdentificador = "a".repeat(64);
		LocalDateTime agora = LocalDateTime.now();

		boolean primeiraInsercao = autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				veiculo.getId(), proprietario.getId(), codigoHash, codigoIdentificador,
				agora, agora.plusMinutes(30));
		boolean segundaInsercao = autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				veiculo.getId(), proprietario.getId(), codigoHash, codigoIdentificador,
				agora, agora.plusMinutes(30));

		assertTrue(primeiraInsercao);
		assertFalse(segundaInsercao);
		AutorizacaoOficina persistida = autorizacaoOficinaRepository
				.findByCodigoIdentificador(codigoIdentificador)
				.orElseThrow();
		assertNotEquals(codigoPuro, persistida.getCodigoHash());
		assertNotEquals(codigoPuro, persistida.getCodigoIdentificador());
	}

	@Test
	void deveViolarConstraintUniqueAoPersistirDuasEntidadesComMesmoIdentificador() {
		Usuario proprietario = persistirProprietario();
		Veiculo veiculo = persistirVeiculo();
		String codigoIdentificador = identificadorCodigoAutorizacao.gerar("K7M4P2XR");

		AutorizacaoOficina primeira = criarAutorizacao(
				veiculo,
				proprietario,
				"$2a$04$2I4jGcKEwRhV7FlZVb7aIe0yLFbTEnFrg1M7DeiO4Yg3FB0jPLzAq",
				codigoIdentificador);
		autorizacaoOficinaRepository.saveAndFlush(primeira);

		AutorizacaoOficina segunda = criarAutorizacao(
				veiculo,
				proprietario,
				"$2a$04$JMvWtptA7qu5PSe4KOE57OdsSaj83UVw7TUAEjJRjzBz58b/9CIGC",
				codigoIdentificador);

		assertThrows(
				DataIntegrityViolationException.class,
				() -> autorizacaoOficinaRepository.saveAndFlush(segunda));
	}

	private Usuario persistirProprietario() {
		Usuario proprietario = new Usuario();
		proprietario.setNome("Proprietário Teste");
		proprietario.setEmail("autorizacao-" + UUID.randomUUID() + "@teste.local");
		proprietario.setSenhaHash("hash-de-teste");
		proprietario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		proprietario.setAtivo(true);
		return usuarioRepository.saveAndFlush(proprietario);
	}

	private Veiculo persistirVeiculo() {
		Veiculo veiculo = new Veiculo();
		veiculo.setPlaca("T" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase());
		veiculo.setMarca("Marca Teste");
		veiculo.setModelo("Modelo Teste");
		veiculo.setQuilometragemAtual(0);
		return veiculoRepository.saveAndFlush(veiculo);
	}

	private AutorizacaoOficina criarAutorizacao(
			Veiculo veiculo,
			Usuario proprietario,
			String codigoHash,
			String codigoIdentificador) {
		LocalDateTime agora = LocalDateTime.now();
		AutorizacaoOficina autorizacao = new AutorizacaoOficina();
		autorizacao.setVeiculo(veiculo);
		autorizacao.setProprietarioGerador(proprietario);
		autorizacao.setCodigoHash(codigoHash);
		autorizacao.setCodigoIdentificador(codigoIdentificador);
		autorizacao.setDataCriacao(agora);
		autorizacao.setDataExpiracao(agora.plusMinutes(30));
		return autorizacao;
	}
}
