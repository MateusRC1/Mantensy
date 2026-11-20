package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoAlerta;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.ItemRegistroRepository.CandidatoProcessamentoTemporal;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class AlertaProcessamentoTemporalTests {

	private static final LocalDate HOJE = LocalDate.of(2026, 11, 20);

	@Mock
	private AlertaRepository alertaRepository;
	@Mock
	private ItemRegistroRepository itemRegistroRepository;
	@Mock
	private VeiculoRepository veiculoRepository;
	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;
	@Mock
	private NotificacaoService notificacaoService;

	private AlertaService alertaService;

	@BeforeEach
	void configurar() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-20T12:00:00Z"), ZoneOffset.UTC);
		alertaService = new AlertaService(
				alertaRepository,
				itemRegistroRepository,
				veiculoRepository,
				propriedadeVeiculoRepository,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository),
				notificacaoService,
				clock,
				1000,
				30,
				100);
		lenient().when(alertaRepository.saveAndFlush(any(Alerta.class))).thenAnswer(invocacao -> {
			Alerta alerta = invocacao.getArgument(0);
			if (alerta.getId() == null) {
				alerta.setId(50L);
			}
			return alerta;
		});
	}

	@Test
	void antesDaJanelaNaoDeveAvaliarNemGerarEvento() {
		when(itemRegistroRepository.findCandidatosProcessamentoTemporal(
				eq(0L),
				eq(HOJE.plusDays(30)),
				eq(StatusRegistroVeiculo.APROVADO),
				eq(StatusAlerta.RESOLVIDO),
				eq(StatusAlerta.ATIVO),
				eq(TipoAlerta.MANUTENCAO_VENCIDA),
				any(Pageable.class))).thenReturn(List.of());

		AlertaService.ResultadoProcessamentoTemporal resultado =
				alertaService.processarAlertasTemporais();

		assertEquals(0, resultado.itensAvaliados());
		assertEquals(0, resultado.eventosGerados());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void entradaNaJanelaDeveCriarProximoENotificarProprietarioAtual() {
		Cenario cenario = prepararCenario(HOJE.plusDays(30), 10000, Optional.empty());

		AlertaService.ResultadoProcessamentoTemporal resultado =
				alertaService.processarAlertasTemporais();

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).saveAndFlush(captor.capture());
		assertEquals(1, resultado.itensAvaliados());
		assertEquals(1, resultado.eventosGerados());
		assertEquals(TipoAlerta.MANUTENCAO_PROXIMA, captor.getValue().getTipo());
		verify(notificacaoService).registrarAlerta(
				cenario.proprietario(),
				captor.getValue(),
				EventoNotificacao.ALERTA_PROXIMO);
	}

	@Test
	void dataLimiteDevePromoverParaVencidoEUsarNovoProprietario() {
		Veiculo veiculo = criarVeiculo();
		ItemRegistro item = criarItem(veiculo, HOJE);
		Alerta alerta = criarAlerta(item, TipoAlerta.MANUTENCAO_PROXIMA);
		Usuario novaProprietaria = criarUsuario(9L, true);
		prepararConsultas(veiculo, item, List.of(alerta));
		prepararPropriedade(veiculo, novaProprietaria);

		AlertaService.ResultadoProcessamentoTemporal resultado =
				alertaService.processarAlertasTemporais();

		assertEquals(1, resultado.eventosGerados());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, alerta.getTipo());
		verify(notificacaoService).registrarAlerta(
				novaProprietaria,
				alerta,
				EventoNotificacao.ALERTA_VENCIDO);
	}

	@Test
	void veiculoSemProprietarioDeveAtualizarAlertaSemCriarNotificacao() {
		Cenario cenario = prepararCenario(HOJE, 10000, Optional.empty());
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(cenario.veiculo().getId()))
				.thenReturn(Optional.empty());

		alertaService.processarAlertasTemporais();

		ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
		verify(alertaRepository).saveAndFlush(captor.capture());
		assertEquals(TipoAlerta.MANUTENCAO_VENCIDA, captor.getValue().getTipo());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void contaInativaNaoDeveCriarNotificacao() {
		Cenario cenario = prepararCenario(HOJE, 10000, Optional.empty());
		prepararPropriedade(cenario.veiculo(), criarUsuario(1L, false));

		alertaService.processarAlertasTemporais();

		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void diaSeguinteAoVencimentoNaoDeveDuplicarEvento() {
		Veiculo veiculo = criarVeiculo();
		ItemRegistro item = criarItem(veiculo, HOJE.minusDays(1));
		Alerta alerta = criarAlerta(item, TipoAlerta.MANUTENCAO_VENCIDA);
		prepararConsultas(veiculo, item, List.of(alerta));

		AlertaService.ResultadoProcessamentoTemporal resultado =
				alertaService.processarAlertasTemporais();

		assertEquals(0, resultado.eventosGerados());
		verify(alertaRepository, never()).saveAndFlush(any());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	@Test
	void alertaResolvidoDeveSerIgnoradoMesmoSeForApresentadoComoCandidato() {
		Veiculo veiculo = criarVeiculo();
		ItemRegistro item = criarItem(veiculo, HOJE);
		Alerta alerta = criarAlerta(item, TipoAlerta.MANUTENCAO_PROXIMA);
		alerta.setStatus(StatusAlerta.RESOLVIDO);
		prepararConsultas(veiculo, item, List.of(alerta));

		AlertaService.ResultadoProcessamentoTemporal resultado =
				alertaService.processarAlertasTemporais();

		assertEquals(0, resultado.eventosGerados());
		verify(alertaRepository, never()).saveAndFlush(any());
		verify(notificacaoService, never()).registrarAlerta(any(), any(), any());
	}

	private Cenario prepararCenario(
			LocalDate dataLimite,
			Integer quilometragemAtual,
			Optional<Alerta> alertaExistente) {
		Veiculo veiculo = criarVeiculo();
		veiculo.setQuilometragemAtual(quilometragemAtual);
		ItemRegistro item = criarItem(veiculo, dataLimite);
		prepararConsultas(veiculo, item, alertaExistente.stream().toList());
		Usuario proprietario = criarUsuario(1L, true);
		prepararPropriedade(veiculo, proprietario);
		return new Cenario(veiculo, proprietario);
	}

	private void prepararConsultas(Veiculo veiculo, ItemRegistro item, List<Alerta> alertas) {
		CandidatoProcessamentoTemporal candidato = new CandidatoProcessamentoTemporal() {
			@Override
			public Long getItemId() {
				return item.getId();
			}

			@Override
			public Long getVeiculoId() {
				return veiculo.getId();
			}
		};
		when(itemRegistroRepository.findCandidatosProcessamentoTemporal(
				eq(0L),
				eq(HOJE.plusDays(30)),
				eq(StatusRegistroVeiculo.APROVADO),
				eq(StatusAlerta.RESOLVIDO),
				eq(StatusAlerta.ATIVO),
				eq(TipoAlerta.MANUTENCAO_VENCIDA),
				any(Pageable.class))).thenReturn(List.of(candidato));
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(itemRegistroRepository.findByIdInComRegistroEVeiculo(List.of(item.getId())))
				.thenReturn(List.of(item));
		when(alertaRepository.findByItemOrigemIdIn(List.of(item.getId()))).thenReturn(alertas);
	}

	private void prepararPropriedade(Veiculo veiculo, Usuario usuario) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setVeiculo(veiculo);
		propriedade.setUsuario(usuario);
		lenient().when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
	}

	private Veiculo criarVeiculo() {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(10L);
		veiculo.setQuilometragemAtual(10000);
		return veiculo;
	}

	private ItemRegistro criarItem(Veiculo veiculo, LocalDate dataLimite) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		ItemRegistro item = new ItemRegistro();
		item.setId(20L);
		item.setRegistro(registro);
		item.setNomeItem("Correia dentada");
		item.setDataLimite(dataLimite);
		return item;
	}

	private Alerta criarAlerta(ItemRegistro item, TipoAlerta tipo) {
		Alerta alerta = new Alerta();
		alerta.setId(50L);
		alerta.setItemOrigem(item);
		alerta.setStatus(StatusAlerta.ATIVO);
		alerta.setTipo(tipo);
		alerta.setMotivo(MotivoAlerta.TEMPO);
		return alerta;
	}

	private Usuario criarUsuario(Long id, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setAtivo(ativo);
		return usuario;
	}

	private record Cenario(Veiculo veiculo, Usuario proprietario) {
	}
}
