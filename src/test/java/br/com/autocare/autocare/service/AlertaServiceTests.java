package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

import br.com.autocare.autocare.entity.Alerta;
import br.com.autocare.autocare.entity.ItemRegistro;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.RegistroVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.MotivoAlerta;
import br.com.autocare.autocare.enums.StatusAlerta;
import br.com.autocare.autocare.enums.StatusRegistroVeiculo;
import br.com.autocare.autocare.enums.TipoAlerta;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AlertaJaResolvidoException;
import br.com.autocare.autocare.exception.AlertaNaoEncontradoException;
import br.com.autocare.autocare.exception.AlertaNaoPertenceAoVeiculoException;
import br.com.autocare.autocare.exception.UsuarioNaoEhProprietarioException;
import br.com.autocare.autocare.repository.AlertaRepository;
import br.com.autocare.autocare.repository.ItemRegistroRepository;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class AlertaServiceTests {

	@Mock
	private AlertaRepository alertaRepository;

	@Mock
	private ItemRegistroRepository itemRegistroRepository;

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	private AlertaService alertaService;

	@BeforeEach
	void configurar() {
		alertaService = new AlertaService(
				alertaRepository,
				itemRegistroRepository,
				veiculoRepository,
				propriedadeVeiculoRepository,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository),
				1000,
				30);
	}

	@Test
	void deveListarAlertasDosVeiculosDoProprietarioAutenticado() {
		Usuario proprietario = new Usuario();
		proprietario.setId(1L);
		proprietario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		Veiculo veiculo = criarVeiculo(10L, 59000);
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(proprietario.getId()))
				.thenReturn(List.of(propriedade));
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of());
		when(alertaRepository.findByItemOrigemRegistroVeiculoIdAndStatusOrderByDataGeracaoDesc(
				veiculo.getId(),
				StatusAlerta.ATIVO)).thenReturn(List.of());

		assertEquals(List.of(), alertaService.listarMeus());
		verify(propriedadeVeiculoRepository)
				.findByUsuarioIdAndDataFimIsNull(proprietario.getId());
	}

	@Test
	void deveImpedirEmpresaDeListarAlertasComoProprietario() {
		Usuario usuarioEmpresa = new Usuario();
		usuarioEmpresa.setId(2L);
		usuarioEmpresa.setTipoUsuario(TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);

		assertThrows(UsuarioNaoEhProprietarioException.class, alertaService::listarMeus);
		verify(propriedadeVeiculoRepository, never()).findByUsuarioIdAndDataFimIsNull(any());
	}

	@Test
	void deveCriarAlertaProximoPorQuilometragem() {
		Veiculo veiculo = criarVeiculo(10L, 59000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		prepararProcessamento(veiculo, item);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).save(captor.capture());
		assertEquals(TipoAlerta.MANUTENCAO_PROXIMA, captor.getValue().getTipo());
		assertEquals(MotivoAlerta.QUILOMETRAGEM, captor.getValue().getMotivo());
		assertEquals(StatusAlerta.ATIVO, captor.getValue().getStatus());
		assertSame(item, captor.getValue().getItemOrigem());
	}

	@Test
	void devePriorizarCriterioVencidoAoDefinirTipoEMotivo() {
		Veiculo veiculo = criarVeiculo(10L, 59000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, LocalDate.now());
		prepararProcessamento(veiculo, item);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).save(captor.capture());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, captor.getValue().getTipo());
		assertEquals(MotivoAlerta.TEMPO, captor.getValue().getMotivo());
	}

	@Test
	void deveDefinirMotivoAmbosQuandoQuilometragemETempoEstiveremVencidos() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, LocalDate.now());
		prepararProcessamento(veiculo, item);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).save(captor.capture());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, captor.getValue().getTipo());
		assertEquals(MotivoAlerta.AMBOS, captor.getValue().getMotivo());
	}

	@Test
	void deveAtualizarMesmoAlertaQuandoManutencaoProximaSeTornarVencida() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		LocalDateTime dataGeracao = LocalDateTime.now().minusDays(5);
		Alerta alertaExistente = new Alerta();
		alertaExistente.setId(30L);
		alertaExistente.setItemOrigem(item);
		alertaExistente.setTipo(TipoAlerta.MANUTENCAO_PROXIMA);
		alertaExistente.setStatus(StatusAlerta.ATIVO);
		alertaExistente.setMotivo(MotivoAlerta.QUILOMETRAGEM);
		alertaExistente.setDataGeracao(dataGeracao);

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemIdAndStatus(item.getId(), StatusAlerta.ATIVO))
				.thenReturn(Optional.of(alertaExistente));

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).save(captor.capture());
		assertSame(alertaExistente, captor.getValue());
		assertEquals(30L, captor.getValue().getId());
		assertEquals(dataGeracao, captor.getValue().getDataGeracao());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, captor.getValue().getTipo());
	}

	@Test
	void naoDeveCriarNovoAlertaQuandoItemJaPossuiAlertaResolvido() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.existsByItemOrigemIdAndStatus(item.getId(), StatusAlerta.RESOLVIDO))
				.thenReturn(true);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(alertaRepository, never()).findByItemOrigemIdAndStatus(any(), any());
		verify(alertaRepository, never()).save(any());
	}

	@Test
	void naoDeveGerarAlertaQuandoItemNaoPossuiLimites() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, null, null);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(alertaRepository, never()).existsByItemOrigemIdAndStatus(any(), any());
		verify(alertaRepository, never()).save(any());
	}

	@Test
	void deveResolverAlertaAtivoDoMesmoVeiculo() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro itemOrigem = criarItem(20L, veiculo, 60000, null);
		ItemRegistro itemResolucao = criarItem(21L, veiculo, 90000, null);
		Alerta alerta = criarAlerta(30L, itemOrigem, StatusAlerta.ATIVO);
		when(alertaRepository.findById(alerta.getId())).thenReturn(Optional.of(alerta));

		alertaService.resolverAlerta(alerta.getId(), itemResolucao, veiculo);

		assertEquals(StatusAlerta.RESOLVIDO, alerta.getStatus());
		assertNotNull(alerta.getDataResolucao());
		assertSame(itemOrigem, alerta.getItemOrigem());
		assertSame(itemResolucao, alerta.getItemResolucao());
		verify(alertaRepository).save(alerta);
	}

	@Test
	void deveImpedirResolucaoDeAlertaInexistente() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro itemResolucao = criarItem(21L, veiculo, 90000, null);
		when(alertaRepository.findById(30L)).thenReturn(Optional.empty());

		assertThrows(
				AlertaNaoEncontradoException.class,
				() -> alertaService.resolverAlerta(30L, itemResolucao, veiculo));
		verify(alertaRepository, never()).save(any());
	}

	@Test
	void deveImpedirNovaResolucaoDeAlertaJaResolvido() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro itemOrigem = criarItem(20L, veiculo, 60000, null);
		ItemRegistro itemResolucao = criarItem(21L, veiculo, 90000, null);
		Alerta alerta = criarAlerta(30L, itemOrigem, StatusAlerta.RESOLVIDO);
		when(alertaRepository.findById(alerta.getId())).thenReturn(Optional.of(alerta));

		assertThrows(
				AlertaJaResolvidoException.class,
				() -> alertaService.resolverAlerta(alerta.getId(), itemResolucao, veiculo));
		verify(alertaRepository, never()).save(any());
	}

	@Test
	void deveImpedirResolucaoDeAlertaDeOutroVeiculo() {
		Veiculo veiculoDoRegistro = criarVeiculo(10L, 60000);
		Veiculo outroVeiculo = criarVeiculo(11L, 60000);
		ItemRegistro itemOrigem = criarItem(20L, outroVeiculo, 60000, null);
		ItemRegistro itemResolucao = criarItem(21L, veiculoDoRegistro, 90000, null);
		Alerta alerta = criarAlerta(30L, itemOrigem, StatusAlerta.ATIVO);
		when(alertaRepository.findById(alerta.getId())).thenReturn(Optional.of(alerta));

		assertThrows(
				AlertaNaoPertenceAoVeiculoException.class,
				() -> alertaService.resolverAlerta(alerta.getId(), itemResolucao, veiculoDoRegistro));
		verify(alertaRepository, never()).save(any());
	}

	private void prepararProcessamento(Veiculo veiculo, ItemRegistro item) {
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemIdAndStatus(item.getId(), StatusAlerta.ATIVO))
				.thenReturn(Optional.empty());
	}

	private Veiculo criarVeiculo(Long id, Integer quilometragemAtual) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setQuilometragemAtual(quilometragemAtual);
		return veiculo;
	}

	private ItemRegistro criarItem(
			Long id,
			Veiculo veiculo,
			Integer quilometragemLimite,
			LocalDate dataLimite) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);

		ItemRegistro item = new ItemRegistro();
		item.setId(id);
		item.setRegistro(registro);
		item.setNomeItem("Óleo do motor");
		item.setQuilometragemLimite(quilometragemLimite);
		item.setDataLimite(dataLimite);
		return item;
	}

	private Alerta criarAlerta(Long id, ItemRegistro itemOrigem, StatusAlerta status) {
		Alerta alerta = new Alerta();
		alerta.setId(id);
		alerta.setItemOrigem(itemOrigem);
		alerta.setStatus(status);
		return alerta;
	}
}
