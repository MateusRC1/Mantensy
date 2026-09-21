package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public class VeiculoCadastroRequest {

	@NotNull(message = "O proprietário é obrigatório")
	private Long proprietarioId;

	@NotBlank(message = "A placa é obrigatória")
	@Pattern(
			regexp = "(?i)^[A-Z]{3}-?(?:[0-9]{4}|[0-9][A-Z][0-9]{2})$",
			message = "Placa inválida"
	)
	private String placa;

	@NotBlank(message = "A marca é obrigatória")
	private String marca;

	@NotBlank(message = "O modelo é obrigatório")
	private String modelo;

	private Integer ano;

	@NotNull(message = "A quilometragem atual é obrigatória")
	@PositiveOrZero(message = "A quilometragem atual deve ser zero ou maior")
	private Integer quilometragemAtual;

	public VeiculoCadastroRequest() {
	}

	public Long getProprietarioId() {
		return proprietarioId;
	}

	public void setProprietarioId(Long proprietarioId) {
		this.proprietarioId = proprietarioId;
	}

	public String getPlaca() {
		return placa;
	}

	public void setPlaca(String placa) {
		this.placa = placa;
	}

	public String getMarca() {
		return marca;
	}

	public void setMarca(String marca) {
		this.marca = marca;
	}

	public String getModelo() {
		return modelo;
	}

	public void setModelo(String modelo) {
		this.modelo = modelo;
	}

	public Integer getAno() {
		return ano;
	}

	public void setAno(Integer ano) {
		this.ano = ano;
	}

	public Integer getQuilometragemAtual() {
		return quilometragemAtual;
	}

	public void setQuilometragemAtual(Integer quilometragemAtual) {
		this.quilometragemAtual = quilometragemAtual;
	}
}
