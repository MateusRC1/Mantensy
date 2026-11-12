package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import br.com.mantensy.dto.EncerramentoPropriedadeRequest;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroQuilometragem;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.TransferenciaVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.enums.OrigemQuilometragem;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.StatusTransferencia;
import br.com.mantensy.enums.TipoAlerta;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroQuilometragemRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.TransferenciaVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest
class EncerramentoPropriedadeIntegracaoTests {

	@Autowired
	private EncerramentoPropriedadeService encerramentoPropriedadeService;

	@Autowired
	private TransferenciaVeiculoService transferenciaVeiculoService;

	@Autowired
	private VeiculoService veiculoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private VeiculoRepository veiculoRepository;

	@MockitoSpyBean
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Autowired
	private TransferenciaVeiculoRepository transferenciaVeiculoRepository;

	@Autowired
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Autowired
	private ItemRegistroRepository itemRegistroRepository;

	@Autowired
	private RegistroQuilometragemRepository registroQuilometragemRepository;

	@Autowired
	private AlertaRepository alertaRepository;

	@Autowired
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private Usuario proprietario;
	private Usuario destinatario;
	private Veiculo veiculo;
	private PropriedadeVeiculo propriedade;
	private RegistroVeiculo registro;
	private ItemRegistro item;
	private RegistroQuilometragem registroQuilometragem;
	private Alerta alerta;
	private AutorizacaoOficina autorizacao;
	private TransferenciaVeiculo transferencia;

	@BeforeEach
	void prepararCenario() {
		String identificador = UUID.randomUUID().toString().replace("-", "");
		proprietario = persistirUsuario("Proprietário", "proprietario-" + identificador + "@teste.local");
		destinatario = persistirUsuario("Destinatário", "destinatario-" + identificador + "@teste.local");

		veiculo = new Veiculo();
		veiculo.setPlaca("E" + identificador.substring(0, 6).toUpperCase());
		veiculo.setMarca("Honda");
		veiculo.setModelo("Civic");
		veiculo.setAno(2022);
		veiculo.setQuilometragemAtual(40_000);
		veiculo = veiculoRepository.saveAndFlush(veiculo);

		propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		propriedade = propriedadeVeiculoRepository.saveAndFlush(propriedade);

		registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(proprietario);
		registro.setTipo(TipoRegistro.MANUTENCAO);
		registro.setData(LocalDateTime.now().minusMonths(1));
		registro.setQuilometragem(39_000);
		registro.setValorTotal(300.0);
		registro.setOrigem(OrigemRegistro.PROPRIETARIO);
		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		registro = registroVeiculoRepository.saveAndFlush(registro);

		item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem("Pastilha de freio");
		item.setQuantidade(1.0);
		item.setValorUnitario(300.0);
		item = itemRegistroRepository.saveAndFlush(item);

		registroQuilometragem = new RegistroQuilometragem();
		registroQuilometragem.setVeiculo(veiculo);
		registroQuilometragem.setQuilometragem(39_000);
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

		autorizacao = new AutorizacaoOficina();
		autorizacao.setVeiculo(veiculo);
		autorizacao.setProprietarioGerador(proprietario);
		autorizacao.setCodigoHash(passwordEncoder.encode("CODIGO123"));
		autorizacao.setCodigoIdentificador(identificador + identificador);
		autorizacao.setDataCriacao(LocalDateTime.now());
		autorizacao.setDataExpiracao(LocalDateTime.now().plusMinutes(30));
		autorizacao = autorizacaoOficinaRepository.saveAndFlush(autorizacao);

		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
	}

	@AfterEach
	void limparCenario() {
		reset(propriedadeVeiculoRepository);
		if (transferencia != null && transferencia.getId() != null) {
			transferenciaVeiculoRepository.deleteById(transferencia.getId());
		}
		if (alerta != null && alerta.getId() != null) {
			alertaRepository.deleteById(alerta.getId());
		}
		if (item != null && item.getId() != null) {
			itemRegistroRepository.deleteById(item.getId());
		}
		if (registroQuilometragem != null && registroQuilometragem.getId() != null) {
			registroQuilometragemRepository.deleteById(registroQuilometragem.getId());
		}
		if (autorizacao != null && autorizacao.getId() != null) {
			autorizacaoOficinaRepository.deleteById(autorizacao.getId());
		}
		if (registro != null && registro.getId() != null) {
			registroVeiculoRepository.deleteById(registro.getId());
		}
		if (veiculo != null && veiculo.getId() != null) {
			List<PropriedadeVeiculo> propriedades = propriedadeVeiculoRepository.findAll().stream()
					.filter(itemPropriedade -> itemPropriedade.getVeiculo().getId().equals(veiculo.getId()))
					.toList();
			propriedadeVeiculoRepository.deleteAll(propriedades);
			veiculoRepository.deleteById(veiculo.getId());
		}
		if (destinatario != null && destinatario.getId() != null) {
			usuarioRepository.deleteById(destinatario.getId());
		}
		if (proprietario != null && proprietario.getId() != null) {
			usuarioRepository.deleteById(proprietario.getId());
		}
	}

	@Test
	void deveEncerrarPreservarHistoricosRevogarAutorizacaoEBloquearAcesso() {
		encerramentoPropriedadeService.encerrar(veiculo.getId(), criarRequest());

		assertFalse(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()).isPresent());
		assertNotNull(propriedadeVeiculoRepository.findById(propriedade.getId()).orElseThrow().getDataFim());
		assertEquals(1, propriedadeVeiculoRepository.findAll().stream()
				.filter(itemPropriedade -> itemPropriedade.getVeiculo().getId().equals(veiculo.getId()))
				.count());
		assertTrueVeiculoEHistoricosPreservados();
		assertNotNull(autorizacaoOficinaRepository.findById(autorizacao.getId()).orElseThrow().getDataRevogacao());
		assertThrows(AcessoNegadoException.class, () -> veiculoService.buscarPorId(veiculo.getId()));
		assertFalse(veiculoService.listarMeus().stream().anyMatch(itemVeiculo -> itemVeiculo.getId().equals(veiculo.getId())));
	}

	@Test
	void devePermitirSomenteUmEncerramentoConcorrente() throws Exception {
		List<Object> resultados = executarConcorrentemente(
				() -> executarEncerramento("encerramento-1"),
				() -> executarEncerramento("encerramento-2"));

		assertEquals(1, resultados.stream().filter("SUCESSO"::equals).count());
		assertEquals(1, resultados.stream().filter(RuntimeException.class::isInstance).count());
		assertFalse(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()).isPresent());
		assertEquals(1, propriedadeVeiculoRepository.findAll().stream()
				.filter(itemPropriedade -> itemPropriedade.getVeiculo().getId().equals(veiculo.getId()))
				.count());
	}

	@Test
	void aceiteConcorrenteDevePrevalecerSobreEncerramentoComTransferenciaPendente() throws Exception {
		transferencia = new TransferenciaVeiculo();
		transferencia.setVeiculo(veiculo);
		transferencia.setSolicitante(proprietario);
		transferencia.setDestinatario(destinatario);
		transferencia.setDataSolicitacao(LocalDateTime.now());
		transferencia.setStatus(StatusTransferencia.PENDENTE);
		transferencia = transferenciaVeiculoRepository.saveAndFlush(transferencia);
		Long transferenciaId = transferencia.getId();
		when(usuarioAutenticadoService.getUsuario()).thenAnswer(invocacao ->
				Thread.currentThread().getName().contains("aceite") ? destinatario : proprietario);

		List<Object> resultados = executarConcorrentemente(
				() -> executarEncerramento("encerramento"),
				() -> executarAceite("aceite", transferenciaId));

		assertEquals(1, resultados.stream().filter("ACEITE"::equals).count());
		assertEquals(1, resultados.stream().filter(RuntimeException.class::isInstance).count());
		assertEquals(StatusTransferencia.ACEITA,
				transferenciaVeiculoRepository.findById(transferenciaId).orElseThrow().getStatus());
		assertEquals(destinatario.getId(), propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(veiculo.getId()).orElseThrow().getUsuario().getId());
	}

	@Test
	void deveReverterRevogacaoQuandoPersistenciaDaPropriedadeFalhar() {
		doThrow(new RuntimeException("falha simulada"))
				.when(propriedadeVeiculoRepository).save(any(PropriedadeVeiculo.class));

		assertThrows(
				RuntimeException.class,
				() -> encerramentoPropriedadeService.encerrar(veiculo.getId(), criarRequest()));

		reset(propriedadeVeiculoRepository);
		assertNull(propriedadeVeiculoRepository.findById(propriedade.getId()).orElseThrow().getDataFim());
		assertNull(autorizacaoOficinaRepository.findById(autorizacao.getId()).orElseThrow().getDataRevogacao());
		assertNotNull(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()).orElseThrow());
	}

	private List<Object> executarConcorrentemente(Callable<Object> primeira, Callable<Object> segunda)
			throws Exception {
		CountDownLatch prontas = new CountDownLatch(2);
		CountDownLatch iniciar = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		Callable<Object> sincronizarPrimeira = () -> executarSincronizado(primeira, prontas, iniciar);
		Callable<Object> sincronizarSegunda = () -> executarSincronizado(segunda, prontas, iniciar);

		try {
			Future<Object> primeiro = executor.submit(sincronizarPrimeira);
			Future<Object> segundo = executor.submit(sincronizarSegunda);
			prontas.await(5, TimeUnit.SECONDS);
			iniciar.countDown();
			return List.of(
					primeiro.get(10, TimeUnit.SECONDS),
					segundo.get(10, TimeUnit.SECONDS));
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

	private Object executarEncerramento(String nomeThread) {
		Thread.currentThread().setName(nomeThread);
		encerramentoPropriedadeService.encerrar(veiculo.getId(), criarRequest());
		return "SUCESSO";
	}

	private Object executarAceite(String nomeThread, Long transferenciaId) {
		Thread.currentThread().setName(nomeThread);
		transferenciaVeiculoService.aceitar(transferenciaId);
		return "ACEITE";
	}

	private void assertTrueVeiculoEHistoricosPreservados() {
		assertNotNull(veiculoRepository.findById(veiculo.getId()).orElseThrow());
		assertNotNull(registroVeiculoRepository.findById(registro.getId()).orElseThrow());
		assertNotNull(itemRegistroRepository.findById(item.getId()).orElseThrow());
		assertNotNull(registroQuilometragemRepository.findById(registroQuilometragem.getId()).orElseThrow());
		Alerta alertaPreservado = alertaRepository.findById(alerta.getId()).orElseThrow();
		assertEquals(StatusAlerta.ATIVO, alertaPreservado.getStatus());
	}

	private EncerramentoPropriedadeRequest criarRequest() {
		EncerramentoPropriedadeRequest request = new EncerramentoPropriedadeRequest();
		request.setSenhaAtual("senha-atual");
		return request;
	}

	private Usuario persistirUsuario(String nome, String email) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash(passwordEncoder.encode("senha-atual"));
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		return usuarioRepository.saveAndFlush(usuario);
	}
}
