package br.com.mantensy.dto;

public class GastoMensalIndicadorResponse {

	private final Integer ano;
	private final Integer mes;
	private final Double manutencao;
	private final Double trocaOleo;
	private final Double abastecimento;

	public GastoMensalIndicadorResponse(Integer ano, Integer mes, Double manutencao,
			Double trocaOleo, Double abastecimento) {
		this.ano = ano;
		this.mes = mes;
		this.manutencao = manutencao;
		this.trocaOleo = trocaOleo;
		this.abastecimento = abastecimento;
	}

	public Integer getAno() {
		return ano;
	}

	public Integer getMes() {
		return mes;
	}

	public Double getManutencao() {
		return manutencao;
	}

	public Double getTrocaOleo() {
		return trocaOleo;
	}

	public Double getAbastecimento() {
		return abastecimento;
	}
}
