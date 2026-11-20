package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoAlerta;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AlertaJaResolvidoException;
import br.com.mantensy.exception.AlertaNaoEncontradoException;
import br.com.mantensy.exception.AlertaNaoPertenceAoVeiculoException;
import br.com.mantensy.exception.UsuarioNaoEhProprietarioException;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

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

	@Mock
	private NotificacaoService notificacaoService;

	private AlertaService alertaService;
	private static final LocalDate HOJE = LocalDate.of(2026, 11, 20);
	private static final Clock CLOCK = Clock.fixed(
			Instant.parse("2026-11-20T12:00:00Z"),
			ZoneOffset.UTC);

	@BeforeEach
	void configurar() {
		alertaService = new AlertaService(
				alertaRepository,
				itemRegistroRepository,
				veiculoRepository,
				propriedadeVeiculoRepository,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository),
				notificacaoService,
				CLOCK,
				1000,
				30,
				100);
		lenient().when(alertaRepository.saveAndFlush(any(Alerta.class))).thenAnswer(invocacao -> {
			Alerta alerta = invocacao.getArgument(0);
			if (alerta.getId() == null) {
				alerta.setId(30L);
			}
			return alerta;
		});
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
		when(alertaRepository.findByItemOrigemRegistroVeiculoIdAndStatusOrderByDataGeracaoDesc(
				veiculo.getId(),
				StatusAlerta.ATIVO)).thenReturn(List.of());

		assertEquals(List.of(), alertaService.listarMeus());
		verify(propriedadeVeiculoRepository)
				.findByUsuarioIdAndDataFimIsNull(proprietario.getId());
		verify(itemRegistroRepository, never())
				.findByRegistroVeiculoIdAndRegistroStatus(any(), any());
		verify(alertaRepository, never()).saveAndFlush(any());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void consultaPorVeiculoNaoDeveProcessarNemCriarNotificacao() {
		Usuario proprietario = criarProprietario(1L, true);
		Veiculo veiculo = criarVeiculo(10L, 70000);
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
		when(alertaRepository.findByItemOrigemRegistroVeiculoIdAndStatusOrderByDataGeracaoDesc(
				veiculo.getId(), StatusAlerta.ATIVO)).thenReturn(List.of());

		assertEquals(List.of(), alertaService.listarAtivosPorVeiculo(veiculo.getId()));

		verify(itemRegistroRepository, never())
				.findByRegistroVeiculoIdAndRegistroStatus(any(), any());
		verify(alertaRepository, never()).saveAndFlush(any());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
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
		verify(alertaRepository).saveAndFlush(captor.capture());
		assertEquals(TipoAlerta.MANUTENCAO_PROXIMA, captor.getValue().getTipo());
		assertEquals(MotivoAlerta.QUILOMETRAGEM, captor.getValue().getMotivo());
		assertEquals(StatusAlerta.ATIVO, captor.getValue().getStatus());
		assertSame(item, captor.getValue().getItemOrigem());
	}

	@Test
	void deveRegistrarNotificacaoAoCriarAlertaProximo() {
		Veiculo veiculo = criarVeiculo(10L, 59000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		Usuario proprietario = criarProprietario(1L, true);
		prepararProcessamento(veiculo, item);
		prepararPropriedadeAtual(veiculo, proprietario);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(notificacaoService).registrarAlerta(
				any(Usuario.class),
				any(Alerta.class),
				org.mockito.ArgumentMatchers.eq(EventoNotificacao.ALERTA_PROXIMO));
	}

	@Test
	void deveRegistrarNotificacaoAoCriarAlertaDiretamenteVencido() {
		Veiculo veiculo = criarVeiculo(10L, 62000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		Usuario proprietario = criarProprietario(1L, true);
		prepararProcessamento(veiculo, item);
		prepararPropriedadeAtual(veiculo, proprietario);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(notificacaoService).registrarAlerta(
				eq(proprietario),
				any(Alerta.class),
				eq(EventoNotificacao.ALERTA_VENCIDO));
	}

	@Test
	void devePriorizarCriterioVencidoAoDefinirTipoEMotivo() {
		Veiculo veiculo = criarVeiculo(10L, 59000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, HOJE);
		prepararProcessamento(veiculo, item);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).saveAndFlush(captor.capture());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, captor.getValue().getTipo());
		assertEquals(MotivoAlerta.TEMPO, captor.getValue().getMotivo());
	}

	@Test
	void deveDefinirMotivoAmbosQuandoQuilometragemETempoEstiveremVencidos() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, HOJE);
		prepararProcessamento(veiculo, item);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).saveAndFlush(captor.capture());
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

		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemId(item.getId()))
				.thenReturn(Optional.of(alertaExistente));
		Usuario proprietario = criarProprietario(1L, true);
		prepararPropriedadeAtual(veiculo, proprietario);

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).saveAndFlush(captor.capture());
		assertSame(alertaExistente, captor.getValue());
		assertEquals(30L, captor.getValue().getId());
		assertEquals(dataGeracao, captor.getValue().getDataGeracao());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, captor.getValue().getTipo());
		verify(notificacaoService).registrarAlerta(
				proprietario,
				alertaExistente,
				EventoNotificacao.ALERTA_VENCIDO);
	}

	@Test
	void naoDeveDuplicarNotificacaoAoReprocessarMesmoTipo() {
		Veiculo veiculo = criarVeiculo(10L, 59000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		Alerta alertaExistente = criarAlerta(30L, item, StatusAlerta.ATIVO);
		alertaExistente.setTipo(TipoAlerta.MANUTENCAO_PROXIMA);
		alertaExistente.setMotivo(MotivoAlerta.QUILOMETRAGEM);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemId(item.getId())).thenReturn(Optional.of(alertaExistente));

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(alertaRepository, never()).saveAndFlush(any());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void mudancaSomenteDoMotivoNaoDeveGerarNotificacao() {
		Veiculo veiculo = criarVeiculo(10L, 59000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, HOJE.plusDays(10));
		Alerta alertaExistente = criarAlerta(30L, item, StatusAlerta.ATIVO);
		alertaExistente.setTipo(TipoAlerta.MANUTENCAO_PROXIMA);
		alertaExistente.setMotivo(MotivoAlerta.QUILOMETRAGEM);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemId(item.getId())).thenReturn(Optional.of(alertaExistente));

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		assertEquals(MotivoAlerta.AMBOS, alertaExistente.getMotivo());
		verify(alertaRepository).saveAndFlush(alertaExistente);
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void naoDeveCriarNovoAlertaQuandoItemJaPossuiAlertaResolvido() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, 60000, null);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		Alerta alertaResolvido = criarAlerta(30L, item, StatusAlerta.RESOLVIDO);
		when(alertaRepository.findByItemOrigemId(item.getId())).thenReturn(Optional.of(alertaResolvido));

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(alertaRepository, never()).saveAndFlush(any());
	}

	@Test
	void naoDeveGerarAlertaQuandoItemNaoPossuiLimites() {
		Veiculo veiculo = criarVeiculo(10L, 60000);
		ItemRegistro item = criarItem(20L, veiculo, null, null);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));

		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		verify(alertaRepository, never()).findByItemOrigemId(any());
		verify(alertaRepository, never()).saveAndFlush(any());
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
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO)).thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemId(item.getId()))
				.thenReturn(Optional.empty());
	}

	private void prepararPropriedadeAtual(Veiculo veiculo, Usuario proprietario) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setVeiculo(veiculo);
		propriedade.setUsuario(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
	}

	private Usuario criarProprietario(Long id, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(ativo);
		return usuario;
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
