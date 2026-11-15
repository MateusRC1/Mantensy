package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import br.com.mantensy.dto.HistoricoManutencoesEmpresaResponse;
import br.com.mantensy.dto.ItemRegistroRequest;
import br.com.mantensy.dto.RegistroVeiculoAprovacaoRequest;
import br.com.mantensy.dto.RegistroVeiculoCadastroRequest;
import br.com.mantensy.dto.RegistroVeiculoResponse;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.CodigoAutorizacaoInvalidoException;
import br.com.mantensy.exception.RegistroJaProcessadoException;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.EmpresaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroQuilometragemRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest(properties = {
		"mantensy.jwt.secret=segredo-exclusivo-para-testes-0123456789",
		"mantensy.autorizacao-oficina.codigo-secret=segredo-exclusivo-para-testes-autorizacao"
})
class RegistroVeiculoEmpresaConcorrenciaTests {

	private static final String CODIGO = "K7M4P2XR";

	@Autowired
	private RegistroVeiculoService registroVeiculoService;

	@Autowired
	private HistoricoManutencaoEmpresaService historicoManutencaoEmpresaService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EmpresaRepository empresaRepository;

	@Autowired
	private VeiculoRepository veiculoRepository;

	@Autowired
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Autowired
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Autowired
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Autowired
	private RegistroQuilometragemRepository registroQuilometragemRepository;

	@Autowired
	private ItemRegistroRepository itemRegistroRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private Usuario proprietario;
	private Usuario usuarioEmpresa;
	private Empresa empresa;
	private Veiculo veiculo;
	private PropriedadeVeiculo propriedade;
	private AutorizacaoOficina autorizacao;

	@BeforeEach
	void prepararDados() {
		String identificadorTeste = UUID.randomUUID().toString().replace("-", "");
		proprietario = persistirUsuario(
				"Proprietário Concorrência",
				"proprietario-" + identificadorTeste + "@teste.local",
				TipoUsuario.PROPRIETARIO);
		usuarioEmpresa = persistirUsuario(
				"Empresa Concorrência",
				"empresa-" + identificadorTeste + "@teste.local",
				TipoUsuario.EMPRESA);

		empresa = new Empresa();
		empresa.setUsuario(usuarioEmpresa);
		empresa.setRazaoSocial("Empresa Teste Concorrência Ltda.");
		empresa.setNomeFantasia("Oficina Concorrência");
		empresa.setCnpj(String.format("%014d", Math.abs(System.nanoTime() % 100_000_000_000_000L)));
		empresa = empresaRepository.saveAndFlush(empresa);

		veiculo = new Veiculo();
		veiculo.setPlaca("T" + identificadorTeste.substring(0, 6).toUpperCase());
		veiculo.setMarca("Marca Teste");
		veiculo.setModelo("Modelo Teste");
		veiculo.setQuilometragemAtual(0);
		veiculo = veiculoRepository.saveAndFlush(veiculo);

		propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusDays(1));
		propriedade = propriedadeVeiculoRepository.saveAndFlush(propriedade);

		autorizacao = new AutorizacaoOficina();
		autorizacao.setVeiculo(veiculo);
		autorizacao.setProprietarioGerador(proprietario);
		autorizacao.setCodigoHash(passwordEncoder.encode(CODIGO));
		autorizacao.setCodigoIdentificador(identificadorCodigoAutorizacao.gerar(CODIGO));
		autorizacao.setDataCriacao(LocalDateTime.now());
		autorizacao.setDataExpiracao(LocalDateTime.now().plusMinutes(30));
		autorizacao = autorizacaoOficinaRepository.saveAndFlush(autorizacao);

		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
	}

	@AfterEach
	void limparDados() {
		if (empresa != null && empresa.getId() != null) {
			List<RegistroVeiculo> registros = registroVeiculoRepository.findByEmpresaIdOrderByDataDesc(empresa.getId());
			registros.forEach(registro -> itemRegistroRepository.deleteAll(
					itemRegistroRepository.findByRegistroId(registro.getId())));
			registroVeiculoRepository.deleteAll(registros);
		}
		if (veiculo != null && veiculo.getId() != null) {
			registroQuilometragemRepository.deleteAll(
					registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId()));
		}
		if (autorizacao != null && autorizacao.getId() != null) {
			autorizacaoOficinaRepository.deleteById(autorizacao.getId());
		}
		if (propriedade != null && propriedade.getId() != null) {
			propriedadeVeiculoRepository.deleteById(propriedade.getId());
		}
		if (empresa != null && empresa.getId() != null) {
			empresaRepository.deleteById(empresa.getId());
		}
		if (veiculo != null && veiculo.getId() != null) {
			veiculoRepository.deleteById(veiculo.getId());
		}
		if (usuarioEmpresa != null && usuarioEmpresa.getId() != null) {
			usuarioRepository.deleteById(usuarioEmpresa.getId());
		}
		if (proprietario != null && proprietario.getId() != null) {
			usuarioRepository.deleteById(proprietario.getId());
		}
	}

	@Test
	void somenteUmaRequisicaoConcorrenteDeveConsumirOCodigoECriarRegistro() throws Exception {
		CountDownLatch requisicoesProntas = new CountDownLatch(2);
		CountDownLatch iniciar = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		Callable<Object> cadastro = () -> {
			requisicoesProntas.countDown();
			iniciar.await(5, TimeUnit.SECONDS);
			try {
				return registroVeiculoService.cadastrar(criarRequest());
			}
			catch (RuntimeException exception) {
				return exception;
			}
		};

		try {
			Future<Object> primeira = executor.submit(cadastro);
			Future<Object> segunda = executor.submit(cadastro);
			requisicoesProntas.await(5, TimeUnit.SECONDS);
			iniciar.countDown();

			Object primeiroResultado = primeira.get(10, TimeUnit.SECONDS);
			Object segundoResultado = segunda.get(10, TimeUnit.SECONDS);
			List<Object> resultados = List.of(primeiroResultado, segundoResultado);

			assertEquals(1, resultados.stream().filter(RegistroVeiculoResponse.class::isInstance).count());
			Object falha = resultados.stream()
					.filter(resultado -> resultado instanceof RuntimeException)
					.findFirst()
					.orElseThrow();
			assertInstanceOf(CodigoAutorizacaoInvalidoException.class, falha);
		}
		finally {
			executor.shutdownNow();
		}

		List<RegistroVeiculo> registros = registroVeiculoRepository.findByEmpresaIdOrderByDataDesc(empresa.getId());
		assertEquals(1, registros.size());
		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, registros.getFirst().getStatus());
		AutorizacaoOficina autorizacaoAtualizada = autorizacaoOficinaRepository.findById(autorizacao.getId())
				.orElseThrow();
		assertNotNull(autorizacaoAtualizada.getDataUtilizacao());
		assertEquals(empresa.getId(), autorizacaoAtualizada.getEmpresaUtilizadora().getId());
	}

	@Test
	void consultaConcorrenteComConsumoNaoDeveCorromperAutorizacao() throws Exception {
		CountDownLatch requisicoesProntas = new CountDownLatch(2);
		CountDownLatch iniciar = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		Callable<Object> consulta = () -> {
			requisicoesProntas.countDown();
			iniciar.await(5, TimeUnit.SECONDS);
			try {
				return historicoManutencaoEmpresaService.consultar(CODIGO);
			}
			catch (RuntimeException exception) {
				return exception;
			}
		};
		Callable<Object> consumo = () -> {
			requisicoesProntas.countDown();
			iniciar.await(5, TimeUnit.SECONDS);
			return registroVeiculoService.cadastrar(criarRequest());
		};

		try {
			Future<Object> resultadoConsulta = executor.submit(consulta);
			Future<Object> resultadoConsumo = executor.submit(consumo);
			requisicoesProntas.await(5, TimeUnit.SECONDS);
			iniciar.countDown();

			Object consultaFinal = resultadoConsulta.get(10, TimeUnit.SECONDS);
			Object consumoFinal = resultadoConsumo.get(10, TimeUnit.SECONDS);

			assertInstanceOf(RegistroVeiculoResponse.class, consumoFinal);
			assertTrue(
					consultaFinal instanceof HistoricoManutencoesEmpresaResponse
							|| consultaFinal instanceof CodigoAutorizacaoInvalidoException);
		}
		finally {
			executor.shutdownNow();
		}

		List<RegistroVeiculo> registros = registroVeiculoRepository.findByEmpresaIdOrderByDataDesc(empresa.getId());
		assertEquals(1, registros.size());
		AutorizacaoOficina autorizacaoAtualizada = autorizacaoOficinaRepository.findById(autorizacao.getId())
				.orElseThrow();
		assertNotNull(autorizacaoAtualizada.getDataUtilizacao());
		assertEquals(empresa.getId(), autorizacaoAtualizada.getEmpresaUtilizadora().getId());
	}

	@Test
	void somenteUmaAprovacaoConcorrenteDeveAplicarOsEfeitosDoRegistro() throws Exception {
		RegistroVeiculoResponse pendente = registroVeiculoService.cadastrar(criarRequest());
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);

		CountDownLatch requisicoesProntas = new CountDownLatch(2);
		CountDownLatch iniciar = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		Callable<Object> aprovacao = () -> {
			requisicoesProntas.countDown();
			iniciar.await(5, TimeUnit.SECONDS);
			try {
				return registroVeiculoService.aprovar(
						pendente.getId(),
						new RegistroVeiculoAprovacaoRequest());
			}
			catch (RuntimeException exception) {
				return exception;
			}
		};

		try {
			Future<Object> primeira = executor.submit(aprovacao);
			Future<Object> segunda = executor.submit(aprovacao);
			requisicoesProntas.await(5, TimeUnit.SECONDS);
			iniciar.countDown();

			List<Object> resultados = List.of(
					primeira.get(10, TimeUnit.SECONDS),
					segunda.get(10, TimeUnit.SECONDS));

			assertEquals(1, resultados.stream().filter(RegistroVeiculoResponse.class::isInstance).count());
			Object falha = resultados.stream()
					.filter(resultado -> resultado instanceof RuntimeException)
					.findFirst()
					.orElseThrow();
			assertInstanceOf(RegistroJaProcessadoException.class, falha);
		}
		finally {
			executor.shutdownNow();
		}

		RegistroVeiculo registro = registroVeiculoRepository.findById(pendente.getId()).orElseThrow();
		assertEquals(StatusRegistroVeiculo.APROVADO, registro.getStatus());
		assertEquals(100, veiculoRepository.findById(veiculo.getId()).orElseThrow().getQuilometragemAtual());
		assertEquals(1,
				registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId()).size());
	}

	private RegistroVeiculoCadastroRequest criarRequest() {
		ItemRegistroRequest item = new ItemRegistroRequest();
		item.setNomeItem("Óleo do motor");
		item.setQuantidade(4.5);
		item.setValorUnitario(50.0);
		item.setIntervaloKm(10000);
		item.setIntervaloMeses(12);

		RegistroVeiculoCadastroRequest request = new RegistroVeiculoCadastroRequest();
		request.setCodigoAutorizacao(CODIGO);
		request.setTipo(TipoRegistro.MANUTENCAO);
		request.setData(LocalDateTime.now());
		request.setQuilometragem(100);
		request.setObservacao("Registro concorrente de teste");
		request.setItens(List.of(item));
		return request;
	}

	private Usuario persistirUsuario(String nome, String email, TipoUsuario tipoUsuario) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-de-teste");
		usuario.setTipoUsuario(tipoUsuario);
		usuario.setAtivo(true);
		return usuarioRepository.saveAndFlush(usuario);
	}
}
