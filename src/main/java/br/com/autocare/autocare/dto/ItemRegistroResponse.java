package br.com.autocare.autocare.dto;

import java.time.LocalDate;

public class ItemRegistroResponse {

	private final Long id;
	private final String nomeItem;
	private final Double quantidade;
	private final Double valorUnitario;
	private final Integer intervaloKm;
	private final Integer intervaloMeses;
	private final Integer quilometragemLimite;
	private final LocalDate dataLimite;

	public ItemRegistroResponse(Long id, String nomeItem, Double quantidade, Double valorUnitario,
			Integer intervaloKm, Integer intervaloMeses, Integer quilometragemLimite, LocalDate dataLimite) {
		this.id = id;
		this.nomeItem = nomeItem;
		this.quantidade = quantidade;
		this.valorUnitario = valorUnitario;
		this.intervaloKm = intervaloKm;
		this.intervaloMeses = intervaloMeses;
		this.quilometragemLimite = quilometragemLimite;
		this.dataLimite = dataLimite;
	}

	public Long getId() {
		return id;
	}

	public String getNomeItem() {
		return nomeItem;
	}

	public Double getQuantidade() {
		return quantidade;
	}

	public Double getValorUnitario() {
		return valorUnitario;
	}

	public Integer getIntervaloKm() {
		return intervaloKm;
	}

	public Integer getIntervaloMeses() {
		return intervaloMeses;
	}

	public Integer getQuilometragemLimite() {
		return quilometragemLimite;
	}

	public LocalDate getDataLimite() {
		return dataLimite;
	}
}
