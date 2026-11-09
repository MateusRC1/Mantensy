package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.dto.GastoMensalIndicadorResponse;
import br.com.mantensy.dto.IndicadoresProprietarioResponse;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroIndicadorAgregado;
import br.com.mantensy.repository.RegistroVeiculoRepository;

@ExtendWith(MockitoExtension.class)
class IndicadorProprietarioServiceTests {

	private static final Clock RELOGIO = Clock.fixed(
			Instant.parse("2026-11-08T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));

	@Mock
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private IndicadorProprietarioService indicadorService;
	private Usuario proprietario;

	@BeforeEach
	void configurar() {
		indicadorService = new IndicadorProprietarioService(
				registroVeiculoRepository,
				propriedadeVeiculoRepository,
				usuarioAutenticadoService,
				RELOGIO);
		proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
	}

	@Test
	void deveRetornarDozeMesesComZerosQuandoUsuarioNaoPossuiRegistros() {
		when(propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(proprietario.getId()))
				.thenReturn(List.of());

		IndicadoresProprietarioResponse resposta = indicadorService.obterIndicadores();

		assertEquals(12, resposta.getPeriodoMeses());
		assertEquals(0L, resposta.getTotalServicosManutencao());
		assertEquals(0.0, resposta.getGastoManutencoes());
		assertEquals(0.0, resposta.getMediaPorServicoManutencao());
		assertEquals(0.0, resposta.getGastoAbastecimentos());
		assertEquals(12, resposta.getGastosPorMes().size());
		assertEquals(2025, resposta.getGastosPorMes().getFirst().getAno());
		assertEquals(12, resposta.getGastosPorMes().getFirst().getMes());
		assertEquals(2026, resposta.getGastosPorMes().getLast().getAno());
		assertEquals(11, resposta.getGastosPorMes().getLast().getMes());
		resposta.getGastosPorMes().forEach(mes -> {
			assertEquals(0.0, mes.getManutencao());
			assertEquals(0.0, mes.getTrocaOleo());
			assertEquals(0.0, mes.getAbastecimento());
		});
		verify(registroVeiculoRepository, never())
				.buscarIndicadoresAgregados(anyList(), any(), any(), any());
	}

	@ParameterizedTest
	@EnumSource(TipoRegistro.class)
	void deveCalcularCadaTipoDeRegistroSeparadamente(TipoRegistro tipo) {
		prepararVeiculosAtuais(10L);
		when(registroVeiculoRepository.buscarIndicadoresAgregados(anyList(), any(), any(), any()))
				.thenReturn(List.of(new AgregadoTeste(tipo, 2026, 10, 2L, 100.0)));

		IndicadoresProprietarioResponse resposta = indicadorService.obterIndicadores();

		long totalEsperado = tipo == TipoRegistro.ABASTECIMENTO ? 0L : 2L;
		double manutencaoEsperada = tipo == TipoRegistro.ABASTECIMENTO ? 0.0 : 100.0;
		double abastecimentoEsperado = tipo == TipoRegistro.ABASTECIMENTO ? 100.0 : 0.0;
		assertEquals(totalEsperado, resposta.getTotalServicosManutencao());
		assertEquals(manutencaoEsperada, resposta.getGastoManutencoes());
		assertEquals(totalEsperado == 0 ? 0.0 : 50.0, resposta.getMediaPorServicoManutencao());
		assertEquals(abastecimentoEsperado, resposta.getGastoAbastecimentos());
		assertEquals(2L, resposta.getRegistrosPorTipo().stream()
				.filter(item -> item.getTipo() == tipo)
				.findFirst()
				.orElseThrow()
				.getQuantidade());
	}

	@Test
	void deveCalcularMisturaDosTresTiposEArredondarMedia() {
		prepararVeiculosAtuais(10L);
		when(registroVeiculoRepository.buscarIndicadoresAgregados(anyList(), any(), any(), any()))
				.thenReturn(List.of(
						new AgregadoTeste(TipoRegistro.MANUTENCAO, 2026, 8, 2L, 500.0),
						new AgregadoTeste(TipoRegistro.TROCA_OLEO, 2026, 9, 1L, 308.33),
						new AgregadoTeste(TipoRegistro.ABASTECIMENTO, 2026, 10, 3L, 600.0)));

		IndicadoresProprietarioResponse resposta = indicadorService.obterIndicadores();

		assertEquals(3L, resposta.getTotalServicosManutencao());
		assertEquals(808.33, resposta.getGastoManutencoes());
		assertEquals(269.44, resposta.getMediaPorServicoManutencao());
		assertEquals(600.0, resposta.getGastoAbastecimentos());
	}

	@Test
	@SuppressWarnings("unchecked")
	void deveConsultarSomenteAprovadosDentroDoPeriodoDosVeiculosAtuais() {
		prepararVeiculosAtuais(10L, 11L);
		when(registroVeiculoRepository.buscarIndicadoresAgregados(anyList(), any(), any(), any()))
				.thenReturn(List.of());
		ArgumentCaptor<List<Long>> veiculosCaptor = ArgumentCaptor.forClass(List.class);
		ArgumentCaptor<StatusRegistroVeiculo> statusCaptor = ArgumentCaptor.forClass(StatusRegistroVeiculo.class);
		ArgumentCaptor<LocalDateTime> inicioCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
		ArgumentCaptor<LocalDateTime> fimCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

		indicadorService.obterIndicadores();

		verify(registroVeiculoRepository).buscarIndicadoresAgregados(
				veiculosCaptor.capture(), statusCaptor.capture(), inicioCaptor.capture(), fimCaptor.capture());
		assertEquals(List.of(10L, 11L), veiculosCaptor.getValue());
		assertEquals(StatusRegistroVeiculo.APROVADO, statusCaptor.getValue());
		assertEquals(LocalDateTime.of(2025, 12, 1, 0, 0), inicioCaptor.getValue());
		assertEquals(LocalDateTime.of(2026, 11, 8, 12, 0), fimCaptor.getValue());
	}

	@Test
	void devePreencherMesesSemRegistroComZero() {
		prepararVeiculosAtuais(10L);
		when(registroVeiculoRepository.buscarIndicadoresAgregados(anyList(), any(), any(), any()))
				.thenReturn(List.of(new AgregadoTeste(TipoRegistro.MANUTENCAO, 2026, 1, 1L, 120.0)));

		IndicadoresProprietarioResponse resposta = indicadorService.obterIndicadores();

		GastoMensalIndicadorResponse janeiro = resposta.getGastosPorMes().stream()
				.filter(mes -> mes.getAno() == 2026 && mes.getMes() == 1)
				.findFirst()
				.orElseThrow();
		GastoMensalIndicadorResponse fevereiro = resposta.getGastosPorMes().stream()
				.filter(mes -> mes.getAno() == 2026 && mes.getMes() == 2)
				.findFirst()
				.orElseThrow();
		assertEquals(120.0, janeiro.getManutencao());
		assertEquals(0.0, fevereiro.getManutencao());
		assertEquals(0.0, fevereiro.getTrocaOleo());
		assertEquals(0.0, fevereiro.getAbastecimento());
	}

	@Test
	void deveImpedirEmpresaDeConsultarIndicadores() {
		when(usuarioAutenticadoService.getUsuario()).thenReturn(criarUsuario(2L, TipoUsuario.EMPRESA));

		assertThrows(AcessoNegadoException.class, () -> indicadorService.obterIndicadores());
		verify(propriedadeVeiculoRepository, never()).findByUsuarioIdAndDataFimIsNull(any());
		verify(registroVeiculoRepository, never())
				.buscarIndicadoresAgregados(anyList(), any(), any(), any());
	}

	private void prepararVeiculosAtuais(Long... ids) {
		List<PropriedadeVeiculo> propriedades = java.util.Arrays.stream(ids)
				.map(this::criarPropriedade)
				.toList();
		when(propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(proprietario.getId()))
				.thenReturn(propriedades);
	}

	private PropriedadeVeiculo criarPropriedade(Long veiculoId) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(veiculoId);
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		return propriedade;
	}

	private Usuario criarUsuario(Long id, TipoUsuario tipo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(tipo);
		usuario.setAtivo(true);
		return usuario;
	}

	private static class AgregadoTeste implements RegistroIndicadorAgregado {

		private final TipoRegistro tipo;
		private final Integer ano;
		private final Integer mes;
		private final Long quantidade;
		private final Double valorTotal;

		AgregadoTeste(TipoRegistro tipo, Integer ano, Integer mes, Long quantidade, Double valorTotal) {
			this.tipo = tipo;
			this.ano = ano;
			this.mes = mes;
			this.quantidade = quantidade;
			this.valorTotal = valorTotal;
		}

		@Override
		public TipoRegistro getTipo() {
			return tipo;
		}

		@Override
		public Integer getAno() {
			return ano;
		}

		@Override
		public Integer getMes() {
			return mes;
		}

		@Override
		public Long getQuantidade() {
			return quantidade;
		}

		@Override
		public Double getValorTotal() {
			return valorTotal;
		}
	}
}
