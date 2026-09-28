package br.com.autocare.autocare.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class ItemRegistroRequest {

	@NotBlank(message = "O nome do item é obrigatório")
	private String nomeItem;

	@NotNull(message = "A quantidade é obrigatória")
	@Positive(message = "A quantidade deve ser maior que zero")
	private Double quantidade;

	@NotNull(message = "O valor unitário é obrigatório")
	@PositiveOrZero(message = "O valor unitário deve ser zero ou maior")
	private Double valorUnitario;

	@Positive(message = "O intervalo em quilômetros deve ser maior que zero")
	private Integer intervaloKm;

	@Positive(message = "O intervalo em meses deve ser maior que zero")
	private Integer intervaloMeses;

	private List<@NotNull(message = "O id do alerta resolvido não pode ser nulo") Long> alertasResolvidosIds;

	public ItemRegistroRequest() {
	}

	public String getNomeItem() {
		return nomeItem;
	}

	public void setNomeItem(String nomeItem) {
		this.nomeItem = nomeItem;
	}

	public Double getQuantidade() {
		return quantidade;
	}

	public void setQuantidade(Double quantidade) {
		this.quantidade = quantidade;
	}

	public Double getValorUnitario() {
		return valorUnitario;
	}

	public void setValorUnitario(Double valorUnitario) {
		this.valorUnitario = valorUnitario;
	}

	public Integer getIntervaloKm() {
		return intervaloKm;
	}

	public void setIntervaloKm(Integer intervaloKm) {
		this.intervaloKm = intervaloKm;
	}

	public Integer getIntervaloMeses() {
		return intervaloMeses;
	}

	public void setIntervaloMeses(Integer intervaloMeses) {
		this.intervaloMeses = intervaloMeses;
	}

	public List<Long> getAlertasResolvidosIds() {
		return alertasResolvidosIds;
	}

	public void setAlertasResolvidosIds(List<Long> alertasResolvidosIds) {
		this.alertasResolvidosIds = alertasResolvidosIds;
	}
}
