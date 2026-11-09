package br.com.mantensy.dto;

import java.util.List;

public class IndicadoresProprietarioResponse {

	private final Integer periodoMeses;
	private final Long totalServicosManutencao;
	private final Double gastoManutencoes;
	private final Double mediaPorServicoManutencao;
	private final Double gastoAbastecimentos;
	private final List<GastoMensalIndicadorResponse> gastosPorMes;
	private final List<RegistroPorTipoIndicadorResponse> registrosPorTipo;

	public IndicadoresProprietarioResponse(Integer periodoMeses, Long totalServicosManutencao,
			Double gastoManutencoes, Double mediaPorServicoManutencao,
			Double gastoAbastecimentos, List<GastoMensalIndicadorResponse> gastosPorMes,
			List<RegistroPorTipoIndicadorResponse> registrosPorTipo) {
		this.periodoMeses = periodoMeses;
		this.totalServicosManutencao = totalServicosManutencao;
		this.gastoManutencoes = gastoManutencoes;
		this.mediaPorServicoManutencao = mediaPorServicoManutencao;
		this.gastoAbastecimentos = gastoAbastecimentos;
		this.gastosPorMes = gastosPorMes;
		this.registrosPorTipo = registrosPorTipo;
	}

	public Integer getPeriodoMeses() {
		return periodoMeses;
	}

	public Long getTotalServicosManutencao() {
		return totalServicosManutencao;
	}

	public Double getGastoManutencoes() {
		return gastoManutencoes;
	}

	public Double getMediaPorServicoManutencao() {
		return mediaPorServicoManutencao;
	}

	public Double getGastoAbastecimentos() {
		return gastoAbastecimentos;
	}

	public List<GastoMensalIndicadorResponse> getGastosPorMes() {
		return gastosPorMes;
	}

	public List<RegistroPorTipoIndicadorResponse> getRegistrosPorTipo() {
		return registrosPorTipo;
	}
}
