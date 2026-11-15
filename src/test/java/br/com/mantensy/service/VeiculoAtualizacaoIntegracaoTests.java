package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import br.com.mantensy.dto.VeiculoAtualizacaoRequest;
import br.com.mantensy.dto.VeiculoResponse;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroQuilometragem;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.enums.OrigemQuilometragem;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoAlerta;
import br.com.mantensy.enums.TipoCombustivel;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroQuilometragemRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest
class VeiculoAtualizacaoIntegracaoTests {

	@Autowired
	private VeiculoService veiculoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private VeiculoRepository veiculoRepository;

	@Autowired
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Autowired
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Autowired
	private ItemRegistroRepository itemRegistroRepository;

	@Autowired
	private RegistroQuilometragemRepository registroQuilometragemRepository;

	@Autowired
	private AlertaRepository alertaRepository;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private Usuario proprietario;
	private final List<Veiculo> veiculos = new ArrayList<>();
	private final List<PropriedadeVeiculo> propriedades = new ArrayList<>();
	private RegistroVeiculo registro;
	private ItemRegistro item;
	private RegistroQuilometragem registroQuilometragem;
	private Alerta alerta;
	private int sufixoPlaca;

	@BeforeEach
	void prepararCenario() {
		sufixoPlaca = Math.floorMod(UUID.randomUUID().hashCode(), 10_000);
		proprietario = new Usuario();
		proprietario.setNome("Proprietário edição");
		proprietario.setEmail("edicao-" + UUID.randomUUID() + "@teste.local");
		proprietario.setSenhaHash("hash-de-teste");
		proprietario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		proprietario.setAtivo(true);
		proprietario = usuarioRepository.saveAndFlush(proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
	}

	@AfterEach
	void limparCenario() {
		if (alerta != null && alerta.getId() != null) {
			alertaRepository.deleteById(alerta.getId());
		}
		if (item != null && item.getId() != null) {
			itemRegistroRepository.deleteById(item.getId());
		}
		if (registro != null && registro.getId() != null) {
			registroVeiculoRepository.deleteById(registro.getId());
		}
		if (registroQuilometragem != null && registroQuilometragem.getId() != null) {
			registroQuilometragemRepository.deleteById(registroQuilometragem.getId());
		}
		propriedadeVeiculoRepository.deleteAll(propriedades);
		veiculoRepository.deleteAll(veiculos);
		if (proprietario != null && proprietario.getId() != null) {
			usuarioRepository.deleteById(proprietario.getId());
		}
	}

	@Test
	void deveAtualizarMesmaEntidadeEPreservarTodosOsHistoricos() {
		Veiculo veiculo = persistirVeiculo("VAA", 42_000);
		persistirPropriedade(veiculo);
		persistirHistoricos(veiculo);
		Long veiculoId = veiculo.getId();
		Long registroId = registro.getId();
		Long itemId = item.getId();
		Long quilometragemId = registroQuilometragem.getId();
		Long alertaId = alerta.getId();

		VeiculoResponse response = veiculoService.atualizar(
				veiculoId,
				criarRequest("VDD", "Marca atualizada", "Modelo atualizado", null));

		assertEquals(veiculoId, response.getId());
		assertEquals(42_000, response.getQuilometragemAtual());
		assertEquals(placa("VDD"), response.getPlaca());
		assertEquals(TipoCombustivel.DIESEL, response.getTipoCombustivel());
		assertEquals(veiculoId, veiculoRepository.findById(veiculoId).orElseThrow().getId());
		assertNotNull(registroVeiculoRepository.findById(registroId).orElseThrow());
		assertNotNull(itemRegistroRepository.findById(itemId).orElseThrow());
		assertNotNull(registroQuilometragemRepository.findById(quilometragemId).orElseThrow());
		assertNotNull(alertaRepository.findById(alertaId).orElseThrow());
		assertEquals(1, propriedadeVeiculoRepository.findAll().stream()
				.filter(propriedade -> propriedade.getVeiculo().getId().equals(veiculoId))
				.count());
	}

	@Test
	void restricaoUnicaDevePreservarIntegridadeEmAlteracoesConcorrentesDePlaca() throws Exception {
		Veiculo primeiroVeiculo = persistirVeiculo("VAA", 10_000);
		Veiculo segundoVeiculo = persistirVeiculo("VBB", 20_000);
		persistirPropriedade(primeiroVeiculo);
		persistirPropriedade(segundoVeiculo);
		String placaConcorrente = placa("VCC");

		List<Object> resultados = executarConcorrentemente(
				() -> veiculoService.atualizar(
						primeiroVeiculo.getId(),
						criarRequest("VCC", "Marca 1", "Modelo 1", 2022)),
				() -> veiculoService.atualizar(
						segundoVeiculo.getId(),
						criarRequest("VCC", "Marca 2", "Modelo 2", 2023)));

		assertEquals(1, resultados.stream().filter(VeiculoResponse.class::isInstance).count());
		assertEquals(1, resultados.stream().filter(RuntimeException.class::isInstance).count());
		assertEquals(1, veiculoRepository.findAll().stream()
				.filter(veiculo -> placaConcorrente.equals(veiculo.getPlaca()))
				.count());
	}

	private List<Object> executarConcorrentemente(Callable<Object> primeira, Callable<Object> segunda)
			throws Exception {
		CountDownLatch prontas = new CountDownLatch(2);
		CountDownLatch iniciar = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		Callable<Object> primeiraSincronizada = () -> executarSincronizado(primeira, prontas, iniciar);
		Callable<Object> segundaSincronizada = () -> executarSincronizado(segunda, prontas, iniciar);

		try {
			Future<Object> primeiroResultado = executor.submit(primeiraSincronizada);
			Future<Object> segundoResultado = executor.submit(segundaSincronizada);
			prontas.await(5, TimeUnit.SECONDS);
			iniciar.countDown();
			return List.of(
					primeiroResultado.get(10, TimeUnit.SECONDS),
					segundoResultado.get(10, TimeUnit.SECONDS));
		}
		finally {
			executor.shutdownNow();
		}
	}

	private Object executarSincronizado(
			Callable<Object> operacao,
			CountDownLatch prontas,
			CountDownLatch iniciar) throws Exception {
		prontas.countDown();
		iniciar.await(5, TimeUnit.SECONDS);
		try {
			return operacao.call();
		}
		catch (RuntimeException exception) {
			return exception;
		}
	}

	private Veiculo persistirVeiculo(String prefixoPlaca, Integer quilometragem) {
		Veiculo veiculo = new Veiculo();
		veiculo.setPlaca(placa(prefixoPlaca));
		veiculo.setMarca("Honda");
		veiculo.setModelo("Civic");
		veiculo.setAno(2022);
		veiculo.setTipoCombustivel(TipoCombustivel.GASOLINA);
		veiculo.setQuilometragemAtual(quilometragem);
		veiculo = veiculoRepository.saveAndFlush(veiculo);
		veiculos.add(veiculo);
		return veiculo;
	}

	private void persistirPropriedade(Veiculo veiculo) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		propriedades.add(propriedadeVeiculoRepository.saveAndFlush(propriedade));
	}

	private void persistirHistoricos(Veiculo veiculo) {
		registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(proprietario);
		registro.setTipo(TipoRegistro.MANUTENCAO);
		registro.setData(LocalDateTime.now().minusMonths(1));
		registro.setQuilometragem(41_000);
		registro.setValorTotal(150.0);
		registro.setOrigem(OrigemRegistro.PROPRIETARIO);
		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		registro = registroVeiculoRepository.saveAndFlush(registro);

		item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem("Filtro de óleo");
		item.setQuantidade(1.0);
		item.setValorUnitario(150.0);
		item = itemRegistroRepository.saveAndFlush(item);

		registroQuilometragem = new RegistroQuilometragem();
		registroQuilometragem.setVeiculo(veiculo);
		registroQuilometragem.setQuilometragem(41_000);
		registroQuilometragem.setDataRegistro(LocalDateTime.now().minusMonths(1));
		registroQuilometragem.setOrigem(OrigemQuilometragem.MANUTENCAO);
		registroQuilometragem = registroQuilometragemRepository.saveAndFlush(registroQuilometragem);

		alerta = new Alerta();
		alerta.setItemOrigem(item);
		alerta.setTipo(TipoAlerta.MANUTENCAO_PROXIMA);
		alerta.setStatus(StatusAlerta.ATIVO);
		alerta.setDataGeracao(LocalDateTime.now().minusDays(1));
		alerta.setMotivo(MotivoAlerta.QUILOMETRAGEM);
		alerta = alertaRepository.saveAndFlush(alerta);
	}

	private VeiculoAtualizacaoRequest criarRequest(
			String prefixoPlaca,
			String marca,
			String modelo,
			Integer ano) {
		VeiculoAtualizacaoRequest request = new VeiculoAtualizacaoRequest();
		request.setMarca(marca);
		request.setModelo(modelo);
		request.setPlaca(placa(prefixoPlaca));
		request.setAno(ano);
		request.setTipoCombustivel(TipoCombustivel.DIESEL);
		return request;
	}

	private String placa(String prefixo) {
		return prefixo + String.format("%04d", sufixoPlaca);
	}
}
