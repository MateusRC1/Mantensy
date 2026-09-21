package br.com.autocare.autocare.dto;

public class VeiculoResponse {

	private final Long id;
	private final String placa;
	private final String marca;
	private final String modelo;
	private final Integer ano;
	private final Integer quilometragemAtual;
	private final Long proprietarioId;

	public VeiculoResponse(Long id, String placa, String marca, String modelo, Integer ano,
			Integer quilometragemAtual, Long proprietarioId) {
		this.id = id;
		this.placa = placa;
		this.marca = marca;
		this.modelo = modelo;
		this.ano = ano;
		this.quilometragemAtual = quilometragemAtual;
		this.proprietarioId = proprietarioId;
	}

	public Long getId() {
		return id;
	}

	public String getPlaca() {
		return placa;
	}

	public String getMarca() {
		return marca;
	}

	public String getModelo() {
		return modelo;
	}

	public Integer getAno() {
		return ano;
	}

	public Integer getQuilometragemAtual() {
		return quilometragemAtual;
	}

	public Long getProprietarioId() {
		return proprietarioId;
	}
}
