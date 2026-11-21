package br.com.mantensy.dto;

import br.com.mantensy.enums.TipoCombustivel;

public class VeiculoResponse {

	private final Long id;
	private final String placa;
	private final String marca;
	private final String modelo;
	private final Integer ano;
	private final Integer quilometragemAtual;
	private final TipoCombustivel tipoCombustivel;
	private final Long proprietarioId;
	private final boolean possuiFoto;

	public VeiculoResponse(Long id, String placa, String marca, String modelo, Integer ano,
			Integer quilometragemAtual, TipoCombustivel tipoCombustivel, Long proprietarioId,
			boolean possuiFoto) {
		this.id = id;
		this.placa = placa;
		this.marca = marca;
		this.modelo = modelo;
		this.ano = ano;
		this.quilometragemAtual = quilometragemAtual;
		this.tipoCombustivel = tipoCombustivel;
		this.proprietarioId = proprietarioId;
		this.possuiFoto = possuiFoto;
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

	public TipoCombustivel getTipoCombustivel() {
		return tipoCombustivel;
	}

	public Long getProprietarioId() {
		return proprietarioId;
	}

	public boolean isPossuiFoto() {
		return possuiFoto;
	}
}
