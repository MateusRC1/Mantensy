package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class AtualizacaoQuilometragemRequest {

	@NotNull(message = "O proprietário é obrigatório")
	private Long proprietarioId;

	@NotNull(message = "A quilometragem é obrigatória")
	@PositiveOrZero(message = "A quilometragem deve ser zero ou maior")
	private Integer quilometragem;

	public AtualizacaoQuilometragemRequest() {
	}

	public Long getProprietarioId() {
		return proprietarioId;
	}

	public void setProprietarioId(Long proprietarioId) {
		this.proprietarioId = proprietarioId;
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public void setQuilometragem(Integer quilometragem) {
		this.quilometragem = quilometragem;
	}
}
