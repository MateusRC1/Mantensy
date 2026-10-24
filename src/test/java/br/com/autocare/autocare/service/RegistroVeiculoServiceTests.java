package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.autocare.autocare.dto.ItemRegistroRequest;
import br.com.autocare.autocare.dto.RegistroVeiculoCadastroRequest;
import br.com.autocare.autocare.dto.RegistroVeiculoResponse;
import br.com.autocare.autocare.entity.Empresa;
import br.com.autocare.autocare.entity.ItemRegistro;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.RegistroVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.OrigemRegistro;
import br.com.autocare.autocare.enums.TipoRegistro;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AlertaDuplicadoNoRegistroException;
import br.com.autocare.autocare.exception.AcessoNegadoException;
import br.com.autocare.autocare.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.autocare.autocare.exception.QuilometragemInvalidaException;
import br.com.autocare.autocare.repository.EmpresaRepository;
import br.com.autocare.autocare.repository.ItemRegistroRepository;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.RegistroVeiculoRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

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

	private RegistroVeiculoService registroVeiculoService;

	@BeforeEach
	void configurar() {
		registroVeiculoService = new RegistroVeiculoService(
				registroVeiculoRepository,
				itemRegistroRepository,
				veiculoRepository,
				empresaRepository,
				registroQuilometragemService,
				alertaService,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository));
	}

	@Test
	void deveCadastrarRegistroDoProprietarioECalcularLimites() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		PropriedadeVeiculo propriedade = criarPropriedade(proprietario, veiculo);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);
		request.getItens().getFirst().setQuantidade(3.0);
		request.getItens().getFirst().setValorUnitario(10.005);

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(20L, response.getId());
		assertEquals(proprietario.getId(), response.getUsuarioRegistradorId());
		assertNull(response.getEmpresaId());
		assertEquals(OrigemRegistro.PROPRIETARIO, response.getOrigem());
		assertEquals(30.02, response.getValorTotal());
		assertEquals(60000, response.getItens().getFirst().getQuilometragemLimite());
		assertEquals(LocalDate.of(2027, 9, 20), response.getItens().getFirst().getDataLimite());
		assertEquals(50000, veiculo.getQuilometragemAtual());
		verify(registroQuilometragemService).atualizarPorRegistro(
				veiculo,
				50000,
				TipoRegistro.TROCA_OLEO);
		verify(alertaService).processarAlertasDoVeiculo(veiculo.getId());
	}

	@Test
	void deveAssociarEmpresaDoUsuarioRegistrador() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = new Empresa();
		empresa.setId(8L);
		empresa.setUsuario(usuarioEmpresa);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 51000);

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.of(empresa));
		prepararPersistencia();

		RegistroVeiculoResponse response = registroVeiculoService.cadastrar(request);

		assertEquals(empresa.getId(), response.getEmpresaId());
		assertEquals(OrigemRegistro.EMPRESA, response.getOrigem());
		verify(propriedadeVeiculoRepository, never()).findByVeiculoIdAndDataFimIsNull(any());
		verify(registroQuilometragemService).atualizarPorRegistro(
				veiculo,
				51000,
				TipoRegistro.TROCA_OLEO);
		verify(alertaService).processarAlertasDoVeiculo(veiculo.getId());
	}

	@Test
	void deveImpedirRegistroQuandoUsuarioEmpresaNaoPossuiEmpresaCadastrada() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 51000);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.empty());

		assertThrows(
				EmpresaNaoEncontradaParaUsuarioException.class,
				() -> registroVeiculoService.cadastrar(request));

		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirRegistroPorProprietarioQueNaoPossuiOVeiculo() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario registrador = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario proprietarioAtual = criarUsuario(3L, TipoUsuario.PROPRIETARIO);
		PropriedadeVeiculo propriedade = criarPropriedade(proprietarioAtual, veiculo);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 50000);

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(registrador);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));

		assertThrows(
				AcessoNegadoException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
		verify(itemRegistroRepository, never()).saveAll(anyList());
	}

	@Test
	void deveImpedirQuilometragemMenorQueAAtual() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		PropriedadeVeiculo propriedade = criarPropriedade(proprietario, veiculo);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 49999);

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
		prepararPersistencia();
		doThrow(new QuilometragemInvalidaException())
				.when(registroQuilometragemService)
				.atualizarPorRegistro(veiculo, 49999, TipoRegistro.TROCA_OLEO);

		assertThrows(
				QuilometragemInvalidaException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroQuilometragemService).atualizarPorRegistro(
				veiculo,
				49999,
				TipoRegistro.TROCA_OLEO);
		verify(alertaService, never()).processarAlertasDoVeiculo(any());
	}

	@Test
	void deveResolverAlertasInformadosPeloNovoItem() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		PropriedadeVeiculo propriedade = criarPropriedade(proprietario, veiculo);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 60500);
		request.getItens().getFirst().setIntervaloKm(30000);
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L));

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
		prepararPersistencia();

		registroVeiculoService.cadastrar(request);

		ArgumentCaptor<ItemRegistro> itemCaptor = ArgumentCaptor.forClass(ItemRegistro.class);
		verify(alertaService).resolverAlerta(eq(40L), itemCaptor.capture(), eq(veiculo));
		assertEquals(30L, itemCaptor.getValue().getId());
		assertEquals(90500, itemCaptor.getValue().getQuilometragemLimite());
		verify(alertaService).processarAlertasDoVeiculo(veiculo.getId());
	}

	@Test
	void deveImpedirAlertaDuplicadoNoMesmoItem() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		PropriedadeVeiculo propriedade = criarPropriedade(proprietario, veiculo);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 60500);
		request.getItens().getFirst().setAlertasResolvidosIds(List.of(40L, 40L));

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));

		assertThrows(
				AlertaDuplicadoNoRegistroException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirMesmoAlertaAssociadoADoisItens() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		PropriedadeVeiculo propriedade = criarPropriedade(proprietario, veiculo);
		RegistroVeiculoCadastroRequest request = criarRequest(veiculo.getId(), 60500);
		ItemRegistroRequest primeiroItem = request.getItens().getFirst();
		primeiroItem.setAlertasResolvidosIds(List.of(40L));
		ItemRegistroRequest segundoItem = criarItemRequest("Disco de freio");
		segundoItem.setAlertasResolvidosIds(List.of(40L));
		request.setItens(List.of(primeiroItem, segundoItem));

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));

		assertThrows(
				AlertaDuplicadoNoRegistroException.class,
				() -> registroVeiculoService.cadastrar(request));
		verify(registroVeiculoRepository, never()).save(any());
	}

	@Test
	void devePermitirEmpresaConsultarRegistroCriadoPorEla() {
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(8L, usuarioEmpresa);
		RegistroVeiculo registro = criarRegistro(20L, empresa);

		when(registroVeiculoRepository.findById(registro.getId())).thenReturn(Optional.of(registro));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId())).thenReturn(Optional.of(empresa));
		when(itemRegistroRepository.findByRegistroId(registro.getId())).thenReturn(List.of());

		RegistroVeiculoResponse response = registroVeiculoService.buscarPorId(registro.getId());

		assertEquals(registro.getId(), response.getId());
		assertEquals(empresa.getId(), response.getEmpresaId());
	}

	@Test
	void deveNegarEmpresaConsultarRegistroDeOutraEmpresa() {
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresaAutenticada = criarEmpresa(8L, usuarioEmpresa);
		Empresa outraEmpresa = criarEmpresa(9L, criarUsuario(3L, TipoUsuario.EMPRESA));
		RegistroVeiculo registro = criarRegistro(20L, outraEmpresa);

		when(registroVeiculoRepository.findById(registro.getId())).thenReturn(Optional.of(registro));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(empresaRepository.findByUsuarioId(usuarioEmpresa.getId()))
				.thenReturn(Optional.of(empresaAutenticada));

		assertThrows(
				AcessoNegadoException.class,
				() -> registroVeiculoService.buscarPorId(registro.getId()));
		verify(itemRegistroRepository, never()).findByRegistroId(any());
	}

	private void prepararPersistencia() {
		when(registroVeiculoRepository.save(any(RegistroVeiculo.class))).thenAnswer(invocacao -> {
			RegistroVeiculo registro = invocacao.getArgument(0);
			registro.setId(20L);
			return registro;
		});
		when(itemRegistroRepository.saveAll(anyList())).thenAnswer(invocacao -> {
			List<ItemRegistro> itens = invocacao.getArgument(0);
			itens.getFirst().setId(30L);
			return itens;
		});
	}

	private RegistroVeiculoCadastroRequest criarRequest(Long veiculoId, Integer quilometragem) {
		ItemRegistroRequest item = criarItemRequest("Óleo do motor");

		RegistroVeiculoCadastroRequest request = new RegistroVeiculoCadastroRequest();
		request.setVeiculoId(veiculoId);
		request.setTipo(TipoRegistro.TROCA_OLEO);
		request.setData(LocalDateTime.of(2026, 9, 20, 10, 0));
		request.setQuilometragem(quilometragem);
		request.setItens(List.of(item));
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

	private Veiculo criarVeiculo(Long id, Integer quilometragemAtual) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setQuilometragemAtual(quilometragemAtual);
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

	private RegistroVeiculo criarRegistro(Long id, Empresa empresa) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setId(id);
		registro.setVeiculo(criarVeiculo(10L, 50000));
		registro.setUsuarioRegistrador(empresa.getUsuario());
		registro.setEmpresa(empresa);
		registro.setTipo(TipoRegistro.MANUTENCAO);
		registro.setData(LocalDateTime.of(2026, 10, 20, 10, 0));
		registro.setQuilometragem(50000);
		registro.setValorTotal(100.0);
		registro.setOrigem(OrigemRegistro.EMPRESA);
		return registro;
	}
}
