package br.com.mantensy.dto;

import java.util.List;

import jakarta.validation.Valid;

public class RegistroVeiculoAprovacaoRequest {

	private List<@Valid ResolucaoAlertaRequest> resolucoesAlertas;

	public RegistroVeiculoAprovacaoRequest() {
	}

	public List<ResolucaoAlertaRequest> getResolucoesAlertas() {
		return resolucoesAlertas;
	}

	public void setResolucoesAlertas(List<ResolucaoAlertaRequest> resolucoesAlertas) {
		this.resolucoesAlertas = resolucoesAlertas;
	}
}
