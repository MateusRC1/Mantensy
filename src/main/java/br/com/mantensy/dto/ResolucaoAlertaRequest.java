package br.com.mantensy.dto;

import jakarta.validation.constraints.NotNull;

public class ResolucaoAlertaRequest {

	@NotNull(message = "O alerta é obrigatório")
	private Long alertaId;

	@NotNull(message = "O item do registro é obrigatório")
	private Long itemRegistroId;

	public ResolucaoAlertaRequest() {
	}

	public Long getAlertaId() {
		return alertaId;
	}

	public void setAlertaId(Long alertaId) {
		this.alertaId = alertaId;
	}

	public Long getItemRegistroId() {
		return itemRegistroId;
	}

	public void setItemRegistroId(Long itemRegistroId) {
		this.itemRegistroId = itemRegistroId;
	}
}
