package br.com.mantensy.dto;

import br.com.mantensy.dto.validation.AnoVeiculoValido;
import br.com.mantensy.dto.validation.PlacaValida;
import br.com.mantensy.enums.TipoCombustivel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class VeiculoAtualizacaoRequest {

	@NotBlank(message = "A marca é obrigatória")
	@Size(max = 255, message = "A marca deve possuir no máximo 255 caracteres")
	private String marca;

	@NotBlank(message = "O modelo é obrigatório")
	@Size(max = 255, message = "O modelo deve possuir no máximo 255 caracteres")
	private String modelo;

	@NotBlank(message = "A placa é obrigatória")
	@PlacaValida
	private String placa;

	@AnoVeiculoValido
	private Integer ano;

	@NotNull(message = "O tipo de combustível é obrigatório")
	private TipoCombustivel tipoCombustivel;

	public VeiculoAtualizacaoRequest() {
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

	public String getPlaca() {
		return placa;
	}

	public void setPlaca(String placa) {
		this.placa = placa;
	}

	public Integer getAno() {
		return ano;
	}

	public void setAno(Integer ano) {
		this.ano = ano;
	}

	public TipoCombustivel getTipoCombustivel() {
		return tipoCombustivel;
	}

	public void setTipoCombustivel(TipoCombustivel tipoCombustivel) {
		this.tipoCombustivel = tipoCombustivel;
	}
}
