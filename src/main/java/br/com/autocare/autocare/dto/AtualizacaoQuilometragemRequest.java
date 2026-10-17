package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class AtualizacaoQuilometragemRequest {

	@NotNull(message = "A quilometragem é obrigatória")
	@PositiveOrZero(message = "A quilometragem deve ser zero ou maior")
	private Integer quilometragem;

	public AtualizacaoQuilometragemRequest() {
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public void setQuilometragem(Integer quilometragem) {
		this.quilometragem = quilometragem;
	}
}
