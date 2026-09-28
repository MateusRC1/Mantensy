package br.com.autocare.autocare.dto;

import java.time.LocalDateTime;

import br.com.autocare.autocare.enums.OrigemQuilometragem;

public class RegistroQuilometragemResponse {

	private final Long id;
	private final Long veiculoId;
	private final Integer quilometragem;
	private final LocalDateTime dataRegistro;
	private final OrigemQuilometragem origem;

	public RegistroQuilometragemResponse(Long id, Long veiculoId, Integer quilometragem,
			LocalDateTime dataRegistro, OrigemQuilometragem origem) {
		this.id = id;
		this.veiculoId = veiculoId;
		this.quilometragem = quilometragem;
		this.dataRegistro = dataRegistro;
		this.origem = origem;
	}

	public Long getId() {
		return id;
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public LocalDateTime getDataRegistro() {
		return dataRegistro;
	}

	public OrigemQuilometragem getOrigem() {
		return origem;
	}
}
