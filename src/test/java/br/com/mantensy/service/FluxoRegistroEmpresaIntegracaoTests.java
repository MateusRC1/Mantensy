package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.AutorizacaoOficinaGeradaResponse;
import br.com.mantensy.dto.IndicadoresProprietarioResponse;
import br.com.mantensy.dto.ItemRegistroRequest;
import br.com.mantensy.dto.RegistroVeiculoAprovacaoRequest;
import br.com.mantensy.dto.RegistroVeiculoCadastroRequest;
import br.com.mantensy.dto.RegistroVeiculoResponse;
import br.com.mantensy.dto.ResolucaoAlertaRequest;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.OrigemQuilometragem;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.CodigoAutorizacaoInvalidoException;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.EmpresaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroQuilometragemRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest
@Transactional
class FluxoRegistroEmpresaIntegracaoTests {

	@Autowired
	private AutorizacaoOficinaService autorizacaoOficinaService;

	@Autowired
	private RegistroVeiculoService registroVeiculoService;

	@Autowired
	private AlertaService alertaService;

	@Autowired
	private IndicadorProprietarioService indicadorProprietarioService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EmpresaRepository empresaRepository;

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

	@Autowired
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Autowired
	private IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private Usuario proprietario;
	private Usuario outroProprietario;
	private Usuario usuarioEmpresa;
	private Empresa empresa;
	private Veiculo veiculo;
	private Alerta alertaAtivo;

	@BeforeEach
	void prepararCenario() {
		String identificador = UUID.randomUUID().toString().replace("-", "");
		proprietario = persistirUsuario(
				"Proprietário Integração",
				"proprietario-" + identificador + "@teste.local",
				TipoUsuario.PROPRIETARIO);
		outroProprietario = persistirUsuario(
				"Outro Proprietário",
				"outro-" + identificador + "@teste.local",
				TipoUsuario.PROPRIETARIO);
		usuarioEmpresa = persistirUsuario(
				"Empresa Integração",
				"empresa-" + identificador + "@teste.local",
				TipoUsuario.EMPRESA);

		empresa = new Empresa();
		empresa.setUsuario(usuarioEmpresa);
		empresa.setRazaoSocial("Oficina Integração Ltda.");
		empresa.setNomeFantasia("Oficina Integração");
		empresa.setCnpj("11222333000181");
		empresa = empresaRepository.saveAndFlush(empresa);

		veiculo = new Veiculo();
		veiculo.setPlaca("TST1A23");
		veiculo.setMarca("Volkswagen");
		veiculo.setModelo("Polo");
		veiculo.setAno(2022);
		veiculo.setQuilometragemAtual(10_000);
		veiculo = veiculoRepository.saveAndFlush(veiculo);

		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		propriedadeVeiculoRepository.saveAndFlush(propriedade);

		RegistroVeiculo registroAnterior = new RegistroVeiculo();
		registroAnterior.setVeiculo(veiculo);
		registroAnterior.setUsuarioRegistrador(proprietario);
		registroAnterior.setTipo(TipoRegistro.MANUTENCAO);
		registroAnterior.setData(LocalDateTime.now().minusMonths(1));
		registroAnterior.setQuilometragem(10_000);
		registroAnterior.setValorTotal(100.0);
		registroAnterior.setOrigem(OrigemRegistro.PROPRIETARIO);
		registroAnterior.setStatus(StatusRegistroVeiculo.APROVADO);
		registroAnterior.setDataRespostaProprietario(LocalDateTime.now().minusMonths(1));
		registroAnterior = registroVeiculoRepository.saveAndFlush(registroAnterior);

		ItemRegistro itemAnterior = new ItemRegistro();
		itemAnterior.setRegistro(registroAnterior);
		itemAnterior.setNomeItem("Pastilha de freio anterior");
		itemAnterior.setQuantidade(1.0);
		itemAnterior.setValorUnitario(100.0);
		itemAnterior.setIntervaloKm(500);
		itemAnterior.setQuilometragemLimite(10_500);
		itemRegistroRepository.saveAndFlush(itemAnterior);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());
		alertaAtivo = alertaRepository
				.findByItemOrigemIdAndStatus(itemAnterior.getId(), StatusAlerta.ATIVO)
				.orElseThrow();
	}

	@Test
	void deveExecutarFluxoCompletoAteAprovacaoComTodosOsEfeitosOficiais() {
		AutorizacaoOficinaGeradaResponse autorizacaoGerada = gerarEValidarAutorizacao();
		RegistroVeiculoResponse pendente = enviarRegistroEmpresa(autorizacaoGerada.codigo());

		assertEquals(OrigemRegistro.EMPRESA, pendente.getOrigem());
		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, pendente.getStatus());
		assertEquals(350.0, pendente.getValorTotal());
		assertEquals(2, pendente.getItens().size());
		assertEquals(10_000, veiculoRepository.findById(veiculo.getId()).orElseThrow().getQuilometragemAtual());
		assertEquals(0, registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId()).size());
		assertEquals(StatusAlerta.ATIVO, alertaRepository.findById(alertaAtivo.getId()).orElseThrow().getStatus());

		autenticar(proprietario);
		assertEquals(List.of(pendente.getId()), registroVeiculoService.listarPendentesMeus().stream()
				.map(RegistroVeiculoResponse::getId)
				.toList());

		autenticar(outroProprietario);
		assertEquals(List.of(), registroVeiculoService.listarPendentesMeus());

		autenticar(usuarioEmpresa);
		assertThrows(AcessoNegadoException.class, registroVeiculoService::listarPendentesMeus);
		assertEquals(1, registroVeiculoService
				.listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo.PENDENTE_APROVACAO).size());

		ResolucaoAlertaRequest resolucao = new ResolucaoAlertaRequest();
		resolucao.setAlertaId(alertaAtivo.getId());
		resolucao.setItemRegistroId(pendente.getItens().getFirst().getId());
		RegistroVeiculoAprovacaoRequest aprovacao = new RegistroVeiculoAprovacaoRequest();
		aprovacao.setResolucoesAlertas(List.of(resolucao));

		autenticar(proprietario);
		RegistroVeiculoResponse aprovado = registroVeiculoService.aprovar(pendente.getId(), aprovacao);

		assertEquals(StatusRegistroVeiculo.APROVADO, aprovado.getStatus());
		assertNotNull(aprovado.getDataRespostaProprietario());
		assertEquals(11_000, veiculoRepository.findById(veiculo.getId()).orElseThrow().getQuilometragemAtual());
		assertEquals(1, registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId()).size());
		assertEquals(OrigemQuilometragem.MANUTENCAO,
				registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId())
						.getFirst().getOrigem());

		Alerta alertaResolvido = alertaRepository.findById(alertaAtivo.getId()).orElseThrow();
		assertEquals(StatusAlerta.RESOLVIDO, alertaResolvido.getStatus());
		assertEquals(pendente.getItens().getFirst().getId(), alertaResolvido.getItemResolucao().getId());
		assertNotNull(alertaResolvido.getDataResolucao());
		assertEquals(0, alertaService.listarMeus().size());
		assertEquals(0, registroVeiculoService.listarPendentesMeus().size());
		assertEquals(2, registroVeiculoService.listarPorVeiculo(veiculo.getId()).size());

		IndicadoresProprietarioResponse indicadores = indicadorProprietarioService.obterIndicadores();
		assertEquals(2L, indicadores.getTotalServicosManutencao());
		assertEquals(450.0, indicadores.getGastoManutencoes());

		autenticar(usuarioEmpresa);
		assertEquals(1, registroVeiculoService
				.listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo.APROVADO).size());
		assertEquals(0, registroVeiculoService
				.listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo.PENDENTE_APROVACAO).size());
		assertEquals(StatusRegistroVeiculo.APROVADO,
				registroVeiculoService.buscarPorId(pendente.getId()).getStatus());
		assertThrows(CodigoAutorizacaoInvalidoException.class,
				() -> autorizacaoOficinaService.validar(autorizacaoGerada.codigo()));
	}

	@Test
	void deveRecusarSemAplicarQualquerEfeitoDoRegistroPendente() {
		AutorizacaoOficinaGeradaResponse autorizacaoGerada = gerarEValidarAutorizacao();
		RegistroVeiculoResponse pendente = enviarRegistroEmpresa(autorizacaoGerada.codigo());

		autenticar(proprietario);
		RegistroVeiculoResponse recusado = registroVeiculoService.recusar(pendente.getId());

		assertEquals(StatusRegistroVeiculo.RECUSADO, recusado.getStatus());
		assertNotNull(recusado.getDataRespostaProprietario());
		assertEquals(10_000, veiculoRepository.findById(veiculo.getId()).orElseThrow().getQuilometragemAtual());
		assertEquals(0, registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId()).size());
		assertEquals(StatusAlerta.ATIVO, alertaRepository.findById(alertaAtivo.getId()).orElseThrow().getStatus());
		assertEquals(1, registroVeiculoService.listarPorVeiculo(veiculo.getId()).size());
		assertEquals(0, registroVeiculoService.listarPendentesMeus().size());

		IndicadoresProprietarioResponse indicadores = indicadorProprietarioService.obterIndicadores();
		assertEquals(1L, indicadores.getTotalServicosManutencao());
		assertEquals(100.0, indicadores.getGastoManutencoes());

		autenticar(usuarioEmpresa);
		assertEquals(1, registroVeiculoService
				.listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo.RECUSADO).size());
		assertEquals(0, registroVeiculoService
				.listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo.APROVADO).size());
		assertEquals(StatusRegistroVeiculo.RECUSADO,
				registroVeiculoService.buscarPorId(pendente.getId()).getStatus());
	}

	private AutorizacaoOficinaGeradaResponse gerarEValidarAutorizacao() {
		autenticar(proprietario);
		LocalDateTime antesDaGeracao = LocalDateTime.now();
		AutorizacaoOficinaGeradaResponse resposta = autorizacaoOficinaService.gerar(veiculo.getId());

		assertFalse(resposta.codigo().isBlank());
		assertFalse(resposta.dataExpiracao().isBefore(antesDaGeracao.plusMinutes(29)));
		assertFalse(resposta.dataExpiracao().isAfter(antesDaGeracao.plusMinutes(31)));

		AutorizacaoOficina persistida = autorizacaoOficinaRepository
				.findByCodigoIdentificador(identificadorCodigoAutorizacao.gerar(resposta.codigo()))
				.orElseThrow();
		assertNotEquals(resposta.codigo(), persistida.getCodigoHash());
		assertNotEquals(resposta.codigo(), persistida.getCodigoIdentificador());
		assertEquals(Duration.ofMinutes(30),
				Duration.between(persistida.getDataCriacao(), persistida.getDataExpiracao()));

		autenticar(usuarioEmpresa);
		var veiculoAutorizado = autorizacaoOficinaService.validar(resposta.codigo());
		assertEquals(veiculo.getPlaca(), veiculoAutorizado.placa());
		assertEquals(veiculo.getModelo(), veiculoAutorizado.modelo());
		return resposta;
	}

	private RegistroVeiculoResponse enviarRegistroEmpresa(String codigo) {
		autenticar(usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = new RegistroVeiculoCadastroRequest();
		request.setCodigoAutorizacao(codigo);
		request.setTipo(TipoRegistro.MANUTENCAO);
		request.setData(LocalDateTime.now());
		request.setQuilometragem(11_000);
		request.setObservacao("Manutenção integrada enviada pela empresa");
		request.setItens(List.of(
				criarItem("Pastilha de freio", 2.0, 150.0, 5_000, 12),
				criarItem("Mão de obra", 1.0, 50.0, null, null)));
		return registroVeiculoService.cadastrar(request);
	}

	private ItemRegistroRequest criarItem(
			String nome,
			Double quantidade,
			Double valorUnitario,
			Integer intervaloKm,
			Integer intervaloMeses) {
		ItemRegistroRequest item = new ItemRegistroRequest();
		item.setNomeItem(nome);
		item.setQuantidade(quantidade);
		item.setValorUnitario(valorUnitario);
		item.setIntervaloKm(intervaloKm);
		item.setIntervaloMeses(intervaloMeses);
		return item;
	}

	private Usuario persistirUsuario(String nome, String email, TipoUsuario tipo) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-de-teste");
		usuario.setTipoUsuario(tipo);
		usuario.setAtivo(true);
		return usuarioRepository.saveAndFlush(usuario);
	}

	private void autenticar(Usuario usuario) {
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
	}
}
