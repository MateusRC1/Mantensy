package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoCombustivel;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.AlertaDuplicadoNoRegistroException;
import br.com.mantensy.exception.AlertaJaResolvidoException;
import br.com.mantensy.exception.AlertaNaoPertenceAoVeiculoException;
import br.com.mantensy.exception.AlertaResolucaoDuplicadoException;
import br.com.mantensy.exception.CodigoAutorizacaoInvalidoException;
import br.com.mantensy.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.mantensy.exception.ItemResolucaoDuplicadoException;
import br.com.mantensy.exception.ItemResolucaoInvalidoException;
import br.com.mantensy.exception.IntervaloAbastecimentoNaoPermitidoException;
import br.com.mantensy.exception.ProdutoAbastecimentoInvalidoException;
import br.com.mantensy.exception.QuilometragemInvalidaException;
import br.com.mantensy.exception.RegistroDesatualizadoException;
import br.com.mantensy.exception.RegistroEmpresaProprietarioAlteradoException;
import br.com.mantensy.exception.RegistroJaProcessadoException;
import br.com.mantensy.exception.ResolucaoAlertaEmpresaNaoPermitidaException;
import br.com.mantensy.exception.ResolucaoAlertaNaoPermitidaException;
import br.com.mantensy.exception.TipoCombustivelVeiculoNaoInformadoException;
import br.com.mantensy.repository.EmpresaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class RegistroVeiculoServiceTests {

	@Mock
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Mock
	private ItemRegistroRepository itemRegistroRepository;

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private EmpresaRepository empresaRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private RegistroQuilometragemService registroQuilometragemService;

	@Mock
	private AlertaService alertaService;

	@Mock
	private AutorizacaoOficinaService autorizacaoOficinaService;

	private RegistroVeiculoService registroVeiculoService;

	@BeforeEach
	void configurar() {
		registroVeiculoService = new RegistroVeiculoService(
				registroVeiculoRepository,
				itemRegistroRepository,
				veiculoRepository,
				empresaRepository,
				propriedadeVeiculoRepository,
				registroQuilometragemService,
				alertaService,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository),
				autorizacaoOficinaService);
	}

	@Test
	void deveCadastrarRegistroDoProprietarioComoAprovadoEAplicarEfeitos() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.getItens().getFirst().setQuantidade(3.0);
		request.getItens().getFirst().setValorUnitario(10.005);
		prepararCadastro(veiculo, proprietario);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(StatusRegistroVeiculo.APROVADO, response.getStatus());
		assertNotNull(response.getDataRespostaProprietario());
		assertEquals(OrigemRegistro.PROPRIETARIO, response.getOrigem());
		assertEquals(30.02, response.getValorTotal());
		assertEquals(60000, response.getItens().getFirst().getQuilometragemLimite());
		assertEquals(LocalDate.of(2027, 9, 20), response.getItens().getFirst().getDataLimite());
		verify(registroQuilometragemService).atualizarPorRegistro(
				veiculo, 50000, TipoRegistro.TROCA_OLEO);
		verify(alertaService).processarAlertasDoVeiculo(veiculo.getId());
	}

	@ParameterizedTest
	@EnumSource(TipoRegistro.class)
	void deveCadastrarRegistroDaEmpresaComoPendenteSemAlertasESemAplicarEfeitos(TipoRegistro tipo) {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		empresa.setNomeFantasia("Oficina Central");
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 51000);
		request.setVeiculoId(null);
		request.setTipo(tipo);
		request.setCodigoAutorizacao("K7M4P2XR");
		if (tipo == TipoRegistro.ABASTECIMENTO) {
			request.getItens().forEach(item -> {
				item.setNomeItem("Gasolina Comum");
				item.setIntervaloKm(null);
				item.setIntervaloMeses(null);
			});
		}

		AutorizacaoOficina autorizacao = prepararCadastroEmpresa(
				request, veiculo, proprietario, usuarioEmpresa, empresa);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, response.getStatus());
		assertNull(response.getDataRespostaProprietario());
		assertEquals(empresa.getId(), response.getEmpresaId());
		assertEquals("Oficina Central", response.getNomeFantasiaEmpresa());
		assertEquals(OrigemRegistro.EMPRESA, response.getOrigem());
		ArgumentCaptor<RegistroVeiculo> captor = ArgumentCaptor.forClass(RegistroVeiculo.class);
		verify(registroVeiculoRepository).save(captor.capture());
		assertSame(proprietario, captor.getValue().getProprietarioNoEnvio());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
		verify(alertaService, never()).processarAlertasDoVeiculo(any());
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
		verify(autorizacaoOficinaService).marcarUtilizada(autorizacao, empresa);
		InOrder ordemPersistencia = org.mockito.Mockito.inOrder(
				registroVeiculoRepository,
				itemRegistroRepository,
				autorizacaoOficinaService);
		ordemPersistencia.verify(registroVeiculoRepository).save(any(RegistroVeiculo.class));
		ordemPersistencia.verify(itemRegistroRepository).saveAll(anyList());
		ordemPersistencia.verify(autorizacaoOficinaService).marcarUtilizada(autorizacao, empresa);
	}

	@Test
	void deveCadastrarRegistroEmpresarialComVariosItensECalcularValorTotal() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(null, 51000);
		request.setCodigoAutorizacao("K7M4P2XR");
		ItemRegistroRequest oleo = criarItemRequest("Óleo do motor");
		setValoresItem(oleo, 4.5, 50.0);
		ItemRegistroRequest filtro = criarItemRequest("Filtro de óleo");
		setValoresItem(filtro, 1.0, 40.0);
		request.setItens(List.of(oleo, filtro));
		AutorizacaoOficina autorizacao = prepararCadastroEmpresa(
				request, veiculo, proprietario, usuarioEmpresa, empresa);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(265.0, response.getValorTotal());
		assertEquals(2, response.getItens().size());
		verify(autorizacaoOficinaService).marcarUtilizada(autorizacao, empresa);
	}

	@Test
	void naoDeveConsumirAutorizacaoQuandoPersistenciaDosItensFalha() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(null, 51000);
		request.setCodigoAutorizacao("K7M4P2XR");
		prepararCadastroEmpresa(request, veiculo, proprietario, usuarioEmpresa, empresa);
		when(registroVeiculoRepository.save(any(RegistroVeiculo.class))).thenAnswer(invocacao -> {
			RegistroVeiculo registro = invocacao.getArgument(0);
			registro.setId(20L);
			return registro;
		});
		when(itemRegistroRepository.saveAll(anyList()))
				.thenThrow(new IllegalStateException("Falha simulada ao persistir itens"));

		assertThrows(IllegalStateException.class, () -> registroVeiculoService.cadastrar(request));

		verify(registroVeiculoRepository).save(any(RegistroVeiculo.class));
		verify(autorizacaoOficinaService, never()).marcarUtilizada(any(), any());
	}

	@Test
	void deveImpedirEmpresaDeInformarResolucaoDeAlerta() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 51000);
		request.setCodigoAutorizacao("K7M4P2XR");
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L));
		prepararCadastroEmpresa(request, veiculo, proprietario, usuarioEmpresa, empresa);

		assertThrows(ResolucaoAlertaEmpresaNaoPermitidaException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
	}

	@Test
	void deveValidarQuilometragemDaPropostaEmpresarialAntesDePersistir() {
		Veiculo veiculo = criarVeiculo(10L, 52000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 51000);
		request.setCodigoAutorizacao("K7M4P2XR");
		prepararCadastroEmpresa(request, veiculo, proprietario, usuarioEmpresa, empresa);
		doThrow(new QuilometragemInvalidaException())
				.when(registroQuilometragemService).validarQuilometragem(veiculo, 51000);

		assertThrows(QuilometragemInvalidaException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(autorizacaoOficinaService, never()).marcarUtilizada(any(), any());
	}

	@Test
	void deveImpedirEmpresaDeCadastrarUsandoSomenteVeiculoId() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 51000);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.of(empresa));
		when(autorizacaoOficinaService.prepararConsumo(null, usuarioEmpresa))
				.thenThrow(new CodigoAutorizacaoInvalidoException());

		assertThrows(CodigoAutorizacaoInvalidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(veiculoRepository, never()).findById(any());
		verify(veiculoRepository, never()).findByIdParaAtualizacao(any());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@ParameterizedTest
	@EnumSource(value = TipoRegistro.class, names = {"MANUTENCAO", "TROCA_OLEO"})
	void deveAprovarRegistroPendenteEAplicarTodosOsEfeitos(TipoRegistro tipo) {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		registro.setTipo(tipo);
		ItemRegistro item = criarItem(30L, registro);
		Alerta alerta = criarAlertaAtivo(40L, veiculo);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));
		when(alertaService.buscarAlertaAtivoDoVeiculo(alerta.getId(), veiculo)).thenReturn(alerta);
		when(registroVeiculoRepository.save(registro)).thenReturn(registro);

		RegistroVeiculoResponse response = registroVeiculoService.aprovar(
				registro.getId(),
				criarAprovacao(criarResolucao(alerta.getId(), item.getId())));

		assertEquals(StatusRegistroVeiculo.APROVADO, response.getStatus());
		assertNotNull(response.getDataRespostaProprietario());
		InOrder ordem = org.mockito.Mockito.inOrder(registroVeiculoRepository, veiculoRepository);
		ordem.verify(registroVeiculoRepository).findVeiculoIdById(registro.getId());
		ordem.verify(veiculoRepository).findByIdParaAtualizacao(veiculo.getId());
		ordem.verify(registroVeiculoRepository).findById(registro.getId());
		verify(alertaService, atLeastOnce()).validarAlertaAtivoDoVeiculo(alerta, veiculo);
		verify(registroQuilometragemService).atualizarPorRegistro(
				veiculo, registro.getQuilometragem(), tipo);
		verify(alertaService).resolverAlerta(alerta, item, veiculo);
		verify(alertaService).processarAlertasDoVeiculo(veiculo.getId());
	}

	@Test
	void deveAprovarRegistroSemResolverAlertas() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro item = criarItem(30L, registro);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));
		when(registroVeiculoRepository.save(registro)).thenReturn(registro);

		RegistroVeiculoResponse response = registroVeiculoService.aprovar(
				registro.getId(),
				criarAprovacao());

		assertEquals(StatusRegistroVeiculo.APROVADO, response.getStatus());
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
		verify(alertaService, never()).resolverAlerta(any(Alerta.class), any(), any());
		verify(registroQuilometragemService).atualizarPorRegistro(
				veiculo, registro.getQuilometragem(), registro.getTipo());
	}

	@Test
	void deveAprovarRegistroResolvendoTresAlertasComItensDiferentes() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro primeiroItem = criarItem(30L, registro);
		ItemRegistro segundoItem = criarItem(31L, registro);
		segundoItem.setNomeItem("Filtro de óleo");
		ItemRegistro terceiroItem = criarItem(32L, registro);
		terceiroItem.setNomeItem("Filtro de ar");
		Alerta primeiroAlerta = criarAlertaAtivo(40L, veiculo);
		Alerta segundoAlerta = criarAlertaAtivo(41L, veiculo);
		Alerta terceiroAlerta = criarAlertaAtivo(42L, veiculo);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId()))
				.thenReturn(List.of(primeiroItem, segundoItem, terceiroItem));
		when(alertaService.buscarAlertaAtivoDoVeiculo(primeiroAlerta.getId(), veiculo))
				.thenReturn(primeiroAlerta);
		when(alertaService.buscarAlertaAtivoDoVeiculo(segundoAlerta.getId(), veiculo))
				.thenReturn(segundoAlerta);
		when(alertaService.buscarAlertaAtivoDoVeiculo(terceiroAlerta.getId(), veiculo))
				.thenReturn(terceiroAlerta);
		when(registroVeiculoRepository.save(registro)).thenReturn(registro);

		registroVeiculoService.aprovar(
				registro.getId(),
				criarAprovacao(
						criarResolucao(primeiroAlerta.getId(), primeiroItem.getId()),
						criarResolucao(segundoAlerta.getId(), segundoItem.getId()),
						criarResolucao(terceiroAlerta.getId(), terceiroItem.getId())));

		verify(alertaService).resolverAlerta(primeiroAlerta, primeiroItem, veiculo);
		verify(alertaService).resolverAlerta(segundoAlerta, segundoItem, veiculo);
		verify(alertaService).resolverAlerta(terceiroAlerta, terceiroItem, veiculo);
	}

	@Test
	void deveRejeitarAlertaDeOutroVeiculoNaAprovacao() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro item = criarItem(30L, registro);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));
		when(alertaService.buscarAlertaAtivoDoVeiculo(40L, veiculo))
				.thenThrow(new AlertaNaoPertenceAoVeiculoException(40L, veiculo.getId()));

		assertThrows(AlertaNaoPertenceAoVeiculoException.class,
				() -> registroVeiculoService.aprovar(
						registro.getId(),
						criarAprovacao(criarResolucao(40L, item.getId()))));
		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, registro.getStatus());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarItemDeOutroRegistroNaAprovacao() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro item = criarItem(30L, registro);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));

		assertThrows(ItemResolucaoInvalidoException.class,
				() -> registroVeiculoService.aprovar(
						registro.getId(),
						criarAprovacao(criarResolucao(40L, 99L))));
		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, registro.getStatus());
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarAlertaDuplicadoNaAprovacao() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro primeiroItem = criarItem(30L, registro);
		ItemRegistro segundoItem = criarItem(31L, registro);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId()))
				.thenReturn(List.of(primeiroItem, segundoItem));

		assertThrows(AlertaResolucaoDuplicadoException.class,
				() -> registroVeiculoService.aprovar(
						registro.getId(),
						criarAprovacao(
								criarResolucao(40L, primeiroItem.getId()),
								criarResolucao(40L, segundoItem.getId()))));
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
		verify(alertaService, never()).resolverAlerta(any(Alerta.class), any(), any());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarMesmoItemAssociadoAMaisDeUmAlertaNaAprovacao() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro item = criarItem(30L, registro);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));

		assertThrows(ItemResolucaoDuplicadoException.class,
				() -> registroVeiculoService.aprovar(
						registro.getId(),
						criarAprovacao(
								criarResolucao(40L, item.getId()),
								criarResolucao(41L, item.getId()))));
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
		verify(alertaService, never()).resolverAlerta(any(Alerta.class), any(), any());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarResolucaoDeAlertaAoAprovarAbastecimento() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		registro.setTipo(TipoRegistro.ABASTECIMENTO);
		ItemRegistro item = criarItem(30L, registro);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));

		assertThrows(ResolucaoAlertaNaoPermitidaException.class,
				() -> registroVeiculoService.aprovar(
						registro.getId(),
						criarAprovacao(criarResolucao(40L, item.getId()))));
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveManterPendenteQuandoQuilometragemFicouDesatualizada() {
		Veiculo veiculo = criarVeiculo(10L, 52000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		registro.setQuilometragem(51000);
		prepararDecisao(registro, proprietario);

		assertThrows(RegistroDesatualizadoException.class,
				() -> registroVeiculoService.aprovar(registro.getId(), criarAprovacao()));

		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, registro.getStatus());
		assertNull(registro.getDataRespostaProprietario());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveFalharAprovacaoCompletaQuandoAlertaDaIntencaoJaFoiResolvido() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		ItemRegistro item = criarItem(30L, registro);
		Alerta alerta = criarAlertaAtivo(40L, veiculo);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of(item));
		when(alertaService.buscarAlertaAtivoDoVeiculo(alerta.getId(), veiculo))
				.thenThrow(new AlertaJaResolvidoException(alerta.getId()));

		assertThrows(AlertaJaResolvidoException.class,
				() -> registroVeiculoService.aprovar(
						registro.getId(),
						criarAprovacao(criarResolucao(alerta.getId(), item.getId()))));

		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, registro.getStatus());
		verify(registroVeiculoRepository, never()).save(any());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
		verify(alertaService, never()).resolverAlerta(any(Alerta.class), any(), any());
	}

	@Test
	void deveImpedirAprovacaoQuandoProprietarioMudou() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietarioNoEnvio = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario novoProprietario = criarUsuario(3L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietarioNoEnvio);
		prepararDecisao(registro, novoProprietario);

		assertThrows(RegistroEmpresaProprietarioAlteradoException.class,
				() -> registroVeiculoService.aprovar(registro.getId(), criarAprovacao()));
		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, registro.getStatus());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
	}

	@Test
	void deveRecusarRegistroSemAplicarEfeitos() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo registro = criarRegistroEmpresarial(20L, veiculo, proprietario);
		prepararDecisao(registro, proprietario);
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of());
		when(registroVeiculoRepository.save(registro)).thenReturn(registro);

		RegistroVeiculoResponse response = registroVeiculoService.recusar(registro.getId());

		assertEquals(StatusRegistroVeiculo.RECUSADO, response.getStatus());
		assertNotNull(response.getDataRespostaProprietario());
		verify(registroQuilometragemService, never()).atualizarPorRegistro(any(), any(), any());
		verify(alertaService, never()).resolverAlerta(any(Alerta.class), any(), any());
		verify(alertaService, never()).processarAlertasDoVeiculo(any());
	}

	@Test
	void deveImpedirNovaDecisaoSobreRegistroJaProcessado() {
		RegistroVeiculo registro = criarRegistroEmpresarial(
				20L,
				criarVeiculo(10L, 50000),
					criarUsuario(1L, TipoUsuario.PROPRIETARIO));
		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		when(registroVeiculoRepository.findVeiculoIdById(registro.getId()))
				.thenReturn(Optional.of(registro.getVeiculo().getId()));
		when(veiculoRepository.findByIdParaAtualizacao(registro.getVeiculo().getId()))
				.thenReturn(Optional.of(registro.getVeiculo()));
		when(registroVeiculoRepository.findById(registro.getId())).thenReturn(Optional.of(registro));

		assertThrows(RegistroJaProcessadoException.class,
				() -> registroVeiculoService.aprovar(registro.getId(), criarAprovacao()));
		assertThrows(RegistroJaProcessadoException.class,
				() -> registroVeiculoService.recusar(registro.getId()));
		verify(usuarioAutenticadoService, never()).getUsuario();
	}

	@Test
	void deveListarSomenteHistoricoAprovadoDoVeiculo() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo aprovado = criarRegistroEmpresarial(20L, veiculo, proprietario);
		aprovado.setStatus(StatusRegistroVeiculo.APROVADO);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietario, veiculo)));
		when(registroVeiculoRepository.findByVeiculoIdAndStatusOrderByDataDesc(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(aprovado));
		when(itemRegistroRepository.findByRegistroId(aprovado.getId())).thenReturn(List.of());

		List<RegistroVeiculoResponse> respostas = registroVeiculoService.listarPorVeiculo(veiculo.getId());

		assertEquals(1, respostas.size());
		assertEquals(StatusRegistroVeiculo.APROVADO, respostas.getFirst().getStatus());
	}

	@Test
	void deveListarPendentesSomenteDosVeiculosAtuaisDoProprietario() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculo pendente = criarRegistroEmpresarial(20L, veiculo, proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(proprietario.getId()))
				.thenReturn(List.of(criarPropriedade(proprietario, veiculo)));
		when(registroVeiculoRepository.findByVeiculoIdInAndStatusOrderByDataDesc(
				List.of(veiculo.getId()), StatusRegistroVeiculo.PENDENTE_APROVACAO))
				.thenReturn(List.of(pendente));
		when(itemRegistroRepository.findByRegistroId(pendente.getId())).thenReturn(List.of());

		List<RegistroVeiculoResponse> respostas = registroVeiculoService.listarPendentesMeus();

		assertEquals(1, respostas.size());
		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, respostas.getFirst().getStatus());
		assertEquals("Honda", respostas.getFirst().getMarcaVeiculo());
		assertEquals("Civic", respostas.getFirst().getModeloVeiculo());
		assertEquals("ABC1D23", respostas.getFirst().getPlacaVeiculo());
	}

	@Test
	void deveListarTodosOsRegistrosEnviadosPelaEmpresaAutenticada() {
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Veiculo veiculo = criarVeiculo(10L, 50000);
		veiculo.setPlaca("ABC1D23");
		RegistroVeiculo pendente = criarRegistroEmpresarial(20L, veiculo, proprietario);
		RegistroVeiculo aprovado = criarRegistroEmpresarial(21L, veiculo, proprietario);
		aprovado.setStatus(StatusRegistroVeiculo.APROVADO);
		RegistroVeiculo recusado = criarRegistroEmpresarial(22L, veiculo, proprietario);
		recusado.setStatus(StatusRegistroVeiculo.RECUSADO);

		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.of(empresa));
		when(registroVeiculoRepository.findByEmpresaIdOrderByDataDesc(empresa.getId()))
				.thenReturn(List.of(pendente, aprovado, recusado));
		when(itemRegistroRepository.findByRegistroId(any())).thenReturn(List.of());

		List<RegistroVeiculoResponse> respostas =
				registroVeiculoService.listarEnviadosPelaMinhaEmpresa(null);

		assertEquals(List.of(
				StatusRegistroVeiculo.PENDENTE_APROVACAO,
				StatusRegistroVeiculo.APROVADO,
				StatusRegistroVeiculo.RECUSADO),
				respostas.stream().map(RegistroVeiculoResponse::getStatus).toList());
		assertEquals("ABC1D23", respostas.getFirst().getPlacaVeiculo());
		verify(registroVeiculoRepository).findByEmpresaIdOrderByDataDesc(empresa.getId());
		verify(registroVeiculoRepository, never())
				.findByEmpresaIdAndStatusOrderByDataDesc(any(), any());
	}

	@Test
	void deveFiltrarRegistrosPeloStatusEDaEmpresaAutenticada() {
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresaAutenticada = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculo aprovado = criarRegistroEmpresarial(
				21L,
				criarVeiculo(10L, 50000),
				criarUsuario(1L, TipoUsuario.PROPRIETARIO));
		aprovado.setStatus(StatusRegistroVeiculo.APROVADO);

		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId()))
				.thenReturn(Optional.of(empresaAutenticada));
		when(registroVeiculoRepository.findByEmpresaIdAndStatusOrderByDataDesc(
				empresaAutenticada.getId(), StatusRegistroVeiculo.APROVADO))
				.thenReturn(List.of(aprovado));
		when(itemRegistroRepository.findByRegistroId(aprovado.getId())).thenReturn(List.of());

		List<RegistroVeiculoResponse> respostas =
				registroVeiculoService.listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo.APROVADO);

		assertEquals(1, respostas.size());
		assertEquals(StatusRegistroVeiculo.APROVADO, respostas.getFirst().getStatus());
		verify(registroVeiculoRepository).findByEmpresaIdAndStatusOrderByDataDesc(
				empresaAutenticada.getId(), StatusRegistroVeiculo.APROVADO);
		verify(registroVeiculoRepository, never()).findByEmpresaIdOrderByDataDesc(any());
	}

	@Test
	void deveImpedirRegistroQuandoUsuarioEmpresaNaoPossuiEmpresaCadastrada() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.empty());

		assertThrows(EmpresaNaoEncontradaParaUsuarioException.class,
				() -> registroVeiculoService.cadastrar(criarRequest(veiculo.getId(), 51000)));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirRegistroPorProprietarioQueNaoPossuiOVeiculo() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario registrador = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario proprietarioAtual = criarUsuario(3L, TipoUsuario.PROPRIETARIO);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(registrador);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, veiculo)));

		assertThrows(AcessoNegadoException.class,
				() -> registroVeiculoService.cadastrar(criarRequest(veiculo.getId(), 50000)));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAlertaDuplicadoAntesDePersistir() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L, 40L));
		prepararCadastro(veiculo, proprietario);

		assertThrows(AlertaDuplicadoNoRegistroException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void devePermitirManutencaoResolverAlerta() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.setTipo(TipoRegistro.MANUTENCAO);
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L));
		Alerta alerta = criarAlertaAtivo(40L, veiculo);
		prepararCadastro(veiculo, proprietario);
		prepararPersistencia();
		when(alertaService.buscarAlertaAtivoDoVeiculo(40L, veiculo)).thenReturn(alerta);

		registroVeiculoService.cadastrar(request);

		verify(alertaService).resolverAlerta(any(Alerta.class), any(ItemRegistro.class), any(Veiculo.class));
	}

	@Test
	void devePermitirTrocaOleoResolverAlerta() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.setTipo(TipoRegistro.TROCA_OLEO);
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L));
		Alerta alerta = criarAlertaAtivo(40L, veiculo);
		prepararCadastro(veiculo, proprietario);
		prepararPersistencia();
		when(alertaService.buscarAlertaAtivoDoVeiculo(40L, veiculo)).thenReturn(alerta);

		registroVeiculoService.cadastrar(request);

		verify(alertaService).resolverAlerta(any(Alerta.class), any(ItemRegistro.class), any(Veiculo.class));
	}

	@Test
	void deveImpedirAbastecimentoDeResolverAlertaAntesDePersistir() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.setTipo(TipoRegistro.ABASTECIMENTO);
		request.getItens().getFirst().setIntervaloKm(null);
		request.getItens().getFirst().setIntervaloMeses(null);
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L));
		prepararCadastro(veiculo, proprietario);

		assertThrows(ResolucaoAlertaNaoPermitidaException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(alertaService, never()).buscarAlertaAtivoDoVeiculo(any(), any());
	}

	@Test
	void deveImpedirAbastecimentoComIntervaloDeQuilometragemAntesDePersistir() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.setTipo(TipoRegistro.ABASTECIMENTO);
		request.getItens().getFirst().setIntervaloMeses(null);
		prepararCadastro(veiculo, proprietario);

		assertThrows(IntervaloAbastecimentoNaoPermitidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(itemRegistroRepository, never()).saveAll(anyList());
	}

	@Test
	void deveImpedirAbastecimentoComIntervaloDeMesesAntesDePersistir() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.setTipo(TipoRegistro.ABASTECIMENTO);
		request.getItens().getFirst().setIntervaloKm(null);
		prepararCadastro(veiculo, proprietario);

		assertThrows(IntervaloAbastecimentoNaoPermitidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(itemRegistroRepository, never()).saveAll(anyList());
	}

	@Test
	void deveImpedirRegistroEmpresarialDeAbastecimentoComIntervalo() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(null, 51000);
		request.setTipo(TipoRegistro.ABASTECIMENTO);
		request.setCodigoAutorizacao("K7M4P2XR");
		AutorizacaoOficina autorizacao = prepararCadastroEmpresa(
				request, veiculo, proprietario, usuarioEmpresa, empresa);

		assertThrows(IntervaloAbastecimentoNaoPermitidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(itemRegistroRepository, never()).saveAll(anyList());
		verify(autorizacaoOficinaService, never()).marcarUtilizada(autorizacao, empresa);
	}

	@ParameterizedTest
	@MethodSource("combustiveisPermitidos")
	void devePermitirCombustivelCompativelNoRegistroDoProprietario(
			TipoCombustivel tipoCombustivel,
			String produto) {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		veiculo.setTipoCombustivel(tipoCombustivel);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(veiculo.getId(), produto);
		prepararCadastro(veiculo, proprietario);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(StatusRegistroVeiculo.APROVADO, response.getStatus());
		assertEquals(produto, response.getItens().getFirst().getNomeItem());
		verify(registroVeiculoRepository).save(any(RegistroVeiculo.class));
	}

	@ParameterizedTest
	@MethodSource("combustiveisIncompativeis")
	void deveRejeitarCombustivelIncompativelNoRegistroDoProprietario(
			TipoCombustivel tipoCombustivel,
			String produto) {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		veiculo.setTipoCombustivel(tipoCombustivel);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(veiculo.getId(), produto);
		prepararCadastro(veiculo, proprietario);

		assertThrows(ProdutoAbastecimentoInvalidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(itemRegistroRepository, never()).saveAll(anyList());
	}

	@Test
	void deveRejeitarAbastecimentoDeVeiculoSemTipoCombustivel() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		veiculo.setTipoCombustivel(null);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(
				veiculo.getId(),
				"Gasolina Comum");
		prepararCadastro(veiculo, proprietario);

		assertThrows(TipoCombustivelVeiculoNaoInformadoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarTextoArbitrarioEmAbastecimento() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(
				veiculo.getId(),
				"Combustível personalizado");
		prepararCadastro(veiculo, proprietario);

		assertThrows(ProdutoAbastecimentoInvalidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void devePersistirDescricaoPadronizadaDoCombustivel() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(
				veiculo.getId(),
				"  gasolina comum  ");
		prepararCadastro(veiculo, proprietario);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals("Gasolina Comum", response.getItens().getFirst().getNomeItem());
	}

	@Test
	void deveAplicarValidacaoDeCombustivelNoRegistroEmpresarial() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		veiculo.setTipoCombustivel(TipoCombustivel.DIESEL);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(null, "Diesel S500 (Comum)");
		request.setCodigoAutorizacao("K7M4P2XR");
		AutorizacaoOficina autorizacao = prepararCadastroEmpresa(
				request, veiculo, proprietario, usuarioEmpresa, empresa);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(StatusRegistroVeiculo.PENDENTE_APROVACAO, response.getStatus());
		assertEquals("Diesel S500 (Comum)", response.getItens().getFirst().getNomeItem());
		verify(autorizacaoOficinaService).marcarUtilizada(autorizacao, empresa);
	}

	@Test
	void deveRejeitarCombustivelIncompativelNoRegistroEmpresarialSemConsumirAutorizacao() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		veiculo.setTipoCombustivel(TipoCombustivel.DIESEL);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarAbastecimentoRequest(null, "Etanol");
		request.setCodigoAutorizacao("K7M4P2XR");
		AutorizacaoOficina autorizacao = prepararCadastroEmpresa(
				request, veiculo, proprietario, usuarioEmpresa, empresa);

		assertThrows(ProdutoAbastecimentoInvalidoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(autorizacaoOficinaService, never()).marcarUtilizada(autorizacao, empresa);
	}

	@ParameterizedTest
	@MethodSource("itensLivresPermitidos")
	void deveManterNomeItemLivreParaManutencaoETrocaOleo(TipoRegistro tipo, String nomeItem) {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.setTipo(tipo);
		request.getItens().getFirst().setNomeItem(nomeItem);
		prepararCadastro(veiculo, proprietario);
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(nomeItem, response.getItens().getFirst().getNomeItem());
	}

	private static Stream<Arguments> combustiveisPermitidos() {
		return Stream.of(
				Arguments.of(TipoCombustivel.GASOLINA, "Gasolina Comum"),
				Arguments.of(TipoCombustivel.GASOLINA, "Gasolina Aditivada"),
				Arguments.of(TipoCombustivel.GASOLINA, "Gasolina Premium"),
				Arguments.of(TipoCombustivel.FLEX, "Gasolina Comum"),
				Arguments.of(TipoCombustivel.FLEX, "Gasolina Aditivada"),
				Arguments.of(TipoCombustivel.FLEX, "Gasolina Premium"),
				Arguments.of(TipoCombustivel.FLEX, "Etanol"),
				Arguments.of(TipoCombustivel.DIESEL, "Diesel S500 (Comum)"),
				Arguments.of(TipoCombustivel.DIESEL, "Diesel S10"));
	}

	private static Stream<Arguments> combustiveisIncompativeis() {
		return Stream.of(
				Arguments.of(TipoCombustivel.GASOLINA, "Etanol"),
				Arguments.of(TipoCombustivel.GASOLINA, "Diesel S10"),
				Arguments.of(TipoCombustivel.FLEX, "Diesel S10"),
				Arguments.of(TipoCombustivel.DIESEL, "Gasolina Comum"),
				Arguments.of(TipoCombustivel.DIESEL, "Etanol"));
	}

	private static Stream<Arguments> itensLivresPermitidos() {
		return Stream.of(
				Arguments.of(TipoRegistro.MANUTENCAO, "Pastilha de freio"),
				Arguments.of(TipoRegistro.MANUTENCAO, "Produto completamente personalizado"),
				Arguments.of(TipoRegistro.TROCA_OLEO, "Óleo 5W-30 Sintético"),
				Arguments.of(TipoRegistro.TROCA_OLEO, "Produto de óleo personalizado"));
	}

	private void prepararCadastro(Veiculo veiculo, Usuario proprietario) {
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietario, veiculo)));
	}

	private AutorizacaoOficina prepararCadastroEmpresa(
			RegistroVeiculoCadastroRequest request,
			Veiculo veiculo,
			Usuario proprietario,
			Usuario usuarioEmpresa,
			Empresa empresa) {
		AutorizacaoOficina autorizacao = new AutorizacaoOficina();
		autorizacao.setId(70L);
		autorizacao.setVeiculo(veiculo);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(autorizacaoOficinaService.prepararConsumo(request.getCodigoAutorizacao(), usuarioEmpresa))
				.thenReturn(new AutorizacaoOficinaService.PreparacaoConsumo(autorizacao, veiculo));
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.of(empresa));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietario, veiculo)));
		return autorizacao;
	}

	private void prepararDecisao(RegistroVeiculo registro, Usuario proprietarioAtual) {
		when(registroVeiculoRepository.findVeiculoIdById(registro.getId()))
				.thenReturn(Optional.of(registro.getVeiculo().getId()));
		when(veiculoRepository.findByIdParaAtualizacao(registro.getVeiculo().getId()))
				.thenReturn(Optional.of(registro.getVeiculo()));
		when(registroVeiculoRepository.findById(registro.getId())).thenReturn(Optional.of(registro));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietarioAtual);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(registro.getVeiculo().getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, registro.getVeiculo())));
	}

	private void prepararPersistencia() {
		when(registroVeiculoRepository.save(any(RegistroVeiculo.class))).thenAnswer(invocacao -> {
			RegistroVeiculo registro = invocacao.getArgument(0);
			registro.setId(20L);
			return registro;
		});
		when(itemRegistroRepository.saveAll(anyList())).thenAnswer(invocacao -> {
			List<ItemRegistro> itens = invocacao.getArgument(0);
			for (int indice = 0; indice < itens.size(); indice++) {
				itens.get(indice).setId(30L + indice);
			}
			return itens;
		});
	}

	private RegistroVeiculoCadastroRequest criarRequest(Long veiculoId, Integer quilometragem) {
		RegistroVeiculoCadastroRequest request = new RegistroVeiculoCadastroRequest();
		request.setVeiculoId(veiculoId);
		request.setTipo(TipoRegistro.TROCA_OLEO);
		request.setData(LocalDateTime.of(2026, 9, 20, 10, 0));
		request.setQuilometragem(quilometragem);
		request.setItens(List.of(criarItemRequest("Óleo do motor")));
		return request;
	}

	private RegistroVeiculoCadastroRequest criarAbastecimentoRequest(Long veiculoId, String produto) {
		RegistroVeiculoCadastroRequest request = criarRequest(veiculoId, 50000);
		request.setTipo(TipoRegistro.ABASTECIMENTO);
		ItemRegistroRequest item = request.getItens().getFirst();
		item.setNomeItem(produto);
		item.setIntervaloKm(null);
		item.setIntervaloMeses(null);
		return request;
	}

	private ItemRegistroRequest criarItemRequest(String nomeItem) {
		ItemRegistroRequest item = new ItemRegistroRequest();
		item.setNomeItem(nomeItem);
		item.setQuantidade(4.0);
		item.setValorUnitario(50.0);
		item.setIntervaloKm(10000);
		item.setIntervaloMeses(12);
		return item;
	}

	private void setValoresItem(ItemRegistroRequest item, Double quantidade, Double valorUnitario) {
		item.setQuantidade(quantidade);
		item.setValorUnitario(valorUnitario);
	}

	private RegistroVeiculo criarRegistroEmpresarial(
			Long id,
			Veiculo veiculo,
			Usuario proprietarioNoEnvio) {
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setId(id);
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(usuarioEmpresa);
		registro.setEmpresa(criarEmpresa(8L, usuarioEmpresa));
		registro.setProprietarioNoEnvio(proprietarioNoEnvio);
		registro.setTipo(TipoRegistro.MANUTENCAO);
		registro.setData(LocalDateTime.of(2026, 10, 20, 10, 0));
		registro.setQuilometragem(50000);
		registro.setValorTotal(100.0);
		registro.setOrigem(OrigemRegistro.EMPRESA);
		registro.setStatus(StatusRegistroVeiculo.PENDENTE_APROVACAO);
		return registro;
	}

	private ItemRegistro criarItem(Long id, RegistroVeiculo registro) {
		ItemRegistro item = new ItemRegistro();
		item.setId(id);
		item.setRegistro(registro);
		item.setNomeItem("Óleo do motor");
		item.setQuantidade(1.0);
		item.setValorUnitario(100.0);
		return item;
	}

	private Alerta criarAlertaAtivo(Long id, Veiculo veiculo) {
		RegistroVeiculo registroOrigem = new RegistroVeiculo();
		registroOrigem.setVeiculo(veiculo);
		ItemRegistro itemOrigem = criarItem(90L, registroOrigem);
		Alerta alerta = new Alerta();
		alerta.setId(id);
		alerta.setItemOrigem(itemOrigem);
		alerta.setStatus(StatusAlerta.ATIVO);
		return alerta;
	}

	private RegistroVeiculoAprovacaoRequest criarAprovacao(ResolucaoAlertaRequest... resolucoes) {
		RegistroVeiculoAprovacaoRequest request = new RegistroVeiculoAprovacaoRequest();
		request.setResolucoesAlertas(List.of(resolucoes));
		return request;
	}

	private ResolucaoAlertaRequest criarResolucao(Long alertaId, Long itemRegistroId) {
		ResolucaoAlertaRequest resolucao = new ResolucaoAlertaRequest();
		resolucao.setAlertaId(alertaId);
		resolucao.setItemRegistroId(itemRegistroId);
		return resolucao;
	}

	private Veiculo criarVeiculo(Long id, Integer quilometragemAtual) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setPlaca("ABC1D23");
		veiculo.setMarca("Honda");
		veiculo.setModelo("Civic");
		veiculo.setQuilometragemAtual(quilometragemAtual);
		veiculo.setTipoCombustivel(TipoCombustivel.FLEX);
		return veiculo;
	}

	private Usuario criarUsuario(Long id, TipoUsuario tipoUsuario) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(tipoUsuario);
		return usuario;
	}

	private PropriedadeVeiculo criarPropriedade(Usuario usuario, Veiculo veiculo) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		return propriedade;
	}

	private Empresa criarEmpresa(Long id, Usuario usuario) {
		Empresa empresa = new Empresa();
		empresa.setId(id);
		empresa.setUsuario(usuario);
		return empresa;
	}
}
