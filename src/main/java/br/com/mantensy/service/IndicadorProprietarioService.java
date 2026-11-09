package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.GastoMensalIndicadorResponse;
import br.com.mantensy.dto.IndicadoresProprietarioResponse;
import br.com.mantensy.dto.RegistroPorTipoIndicadorResponse;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroIndicadorAgregado;
import br.com.mantensy.repository.RegistroVeiculoRepository;

@Service
public class IndicadorProprietarioService {

	private static final int PERIODO_MESES = 12;

	private final RegistroVeiculoRepository registroVeiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final Clock relogio;

	@Autowired
	public IndicadorProprietarioService(
			RegistroVeiculoRepository registroVeiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			UsuarioAutenticadoService usuarioAutenticadoService) {
		this(registroVeiculoRepository, propriedadeVeiculoRepository,
				usuarioAutenticadoService, Clock.systemDefaultZone());
	}

	IndicadorProprietarioService(
			RegistroVeiculoRepository registroVeiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			Clock relogio) {
		this.registroVeiculoRepository = registroVeiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public IndicadoresProprietarioResponse obterIndicadores() {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}

		YearMonth mesAtual = YearMonth.now(relogio);
		YearMonth primeiroMes = mesAtual.minusMonths(PERIODO_MESES - 1L);
		LocalDateTime inicio = primeiroMes.atDay(1).atStartOfDay();
		LocalDateTime fim = LocalDateTime.now(relogio);
		List<Long> veiculoIds = propriedadeVeiculoRepository
				.findByUsuarioIdAndDataFimIsNull(proprietario.getId()).stream()
				.map(propriedade -> propriedade.getVeiculo().getId())
				.distinct()
				.toList();

		List<RegistroIndicadorAgregado> agregados = veiculoIds.isEmpty()
				? List.of()
				: registroVeiculoRepository.buscarIndicadoresAgregados(
						veiculoIds,
						StatusRegistroVeiculo.APROVADO,
						inicio,
						fim);

		return montarResposta(primeiroMes, agregados);
	}

	private IndicadoresProprietarioResponse montarResposta(
			YearMonth primeiroMes,
			List<RegistroIndicadorAgregado> agregados) {
		Map<YearMonth, EnumMap<TipoRegistro, Double>> gastosMensais = criarMesesVazios(primeiroMes);
		EnumMap<TipoRegistro, Long> quantidades = new EnumMap<>(TipoRegistro.class);
		EnumMap<TipoRegistro, Double> gastos = new EnumMap<>(TipoRegistro.class);
		for (TipoRegistro tipo : TipoRegistro.values()) {
			quantidades.put(tipo, 0L);
			gastos.put(tipo, 0.0);
		}

		for (RegistroIndicadorAgregado agregado : agregados) {
			TipoRegistro tipo = agregado.getTipo();
			YearMonth mes = YearMonth.of(agregado.getAno(), agregado.getMes());
			double valor = agregado.getValorTotal() == null ? 0.0 : agregado.getValorTotal();
			long quantidade = agregado.getQuantidade() == null ? 0L : agregado.getQuantidade();

			quantidades.merge(tipo, quantidade, Long::sum);
			gastos.merge(tipo, valor, Double::sum);
			if (gastosMensais.containsKey(mes)) {
				gastosMensais.get(mes).merge(tipo, valor, Double::sum);
			}
		}

		long totalServicos = quantidades.get(TipoRegistro.MANUTENCAO)
				+ quantidades.get(TipoRegistro.TROCA_OLEO);
		double gastoManutencoes = gastos.get(TipoRegistro.MANUTENCAO)
				+ gastos.get(TipoRegistro.TROCA_OLEO);
		double mediaManutencao = totalServicos == 0 ? 0.0 : gastoManutencoes / totalServicos;

		List<GastoMensalIndicadorResponse> gastosPorMes = gastosMensais.entrySet().stream()
				.map(entrada -> new GastoMensalIndicadorResponse(
						entrada.getKey().getYear(),
						entrada.getKey().getMonthValue(),
						arredondar(entrada.getValue().get(TipoRegistro.MANUTENCAO)),
						arredondar(entrada.getValue().get(TipoRegistro.TROCA_OLEO)),
						arredondar(entrada.getValue().get(TipoRegistro.ABASTECIMENTO))))
				.toList();
		List<RegistroPorTipoIndicadorResponse> registrosPorTipo = List.of(
				new RegistroPorTipoIndicadorResponse(
						TipoRegistro.MANUTENCAO, quantidades.get(TipoRegistro.MANUTENCAO)),
				new RegistroPorTipoIndicadorResponse(
						TipoRegistro.TROCA_OLEO, quantidades.get(TipoRegistro.TROCA_OLEO)),
				new RegistroPorTipoIndicadorResponse(
						TipoRegistro.ABASTECIMENTO, quantidades.get(TipoRegistro.ABASTECIMENTO)));

		return new IndicadoresProprietarioResponse(
				PERIODO_MESES,
				totalServicos,
				arredondar(gastoManutencoes),
				arredondar(mediaManutencao),
				arredondar(gastos.get(TipoRegistro.ABASTECIMENTO)),
				gastosPorMes,
				registrosPorTipo);
	}

	private Map<YearMonth, EnumMap<TipoRegistro, Double>> criarMesesVazios(YearMonth primeiroMes) {
		Map<YearMonth, EnumMap<TipoRegistro, Double>> meses = new LinkedHashMap<>();
		for (int indice = 0; indice < PERIODO_MESES; indice++) {
			EnumMap<TipoRegistro, Double> valores = new EnumMap<>(TipoRegistro.class);
			for (TipoRegistro tipo : TipoRegistro.values()) {
				valores.put(tipo, 0.0);
			}
			meses.put(primeiroMes.plusMonths(indice), valores);
		}
		return meses;
	}

	private double arredondar(double valor) {
		return Math.round(valor * 100.0) / 100.0;
	}
}
