package br.com.mantensy.dto;

import br.com.mantensy.enums.TipoRegistro;

public class RegistroPorTipoIndicadorResponse {

	private final TipoRegistro tipo;
	private final Long quantidade;

	public RegistroPorTipoIndicadorResponse(TipoRegistro tipo, Long quantidade) {
		this.tipo = tipo;
		this.quantidade = quantidade;
	}

	public TipoRegistro getTipo() {
		return tipo;
	}

	public Long getQuantidade() {
		return quantidade;
	}
}
