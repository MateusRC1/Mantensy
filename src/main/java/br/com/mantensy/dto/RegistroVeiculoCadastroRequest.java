package br.com.mantensy.dto;

import java.time.LocalDateTime;
import java.util.List;

import br.com.mantensy.enums.TipoRegistro;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class RegistroVeiculoCadastroRequest {

	private Long veiculoId;

	private String codigoAutorizacao;

	@NotNull(message = "O tipo de registro é obrigatório")
	private TipoRegistro tipo;

	@NotNull(message = "A data é obrigatória")
	private LocalDateTime data;

	@NotNull(message = "A quilometragem é obrigatória")
	@PositiveOrZero(message = "A quilometragem deve ser zero ou maior")
	private Integer quilometragem;

	private String observacao;

	@Valid
	@NotNull(message = "Os itens são obrigatórios")
	@Size(min = 1, message = "O registro deve possuir pelo menos um item")
	private List<ItemRegistroRequest> itens;

	public RegistroVeiculoCadastroRequest() {
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public void setVeiculoId(Long veiculoId) {
		this.veiculoId = veiculoId;
	}

	public String getCodigoAutorizacao() {
		return codigoAutorizacao;
	}

	public void setCodigoAutorizacao(String codigoAutorizacao) {
		this.codigoAutorizacao = codigoAutorizacao;
	}

	public TipoRegistro getTipo() {
		return tipo;
	}

	public void setTipo(TipoRegistro tipo) {
		this.tipo = tipo;
	}

	public LocalDateTime getData() {
		return data;
	}

	public void setData(LocalDateTime data) {
		this.data = data;
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public void setQuilometragem(Integer quilometragem) {
		this.quilometragem = quilometragem;
	}

	public String getObservacao() {
		return observacao;
	}

	public void setObservacao(String observacao) {
		this.observacao = observacao;
	}

	public List<ItemRegistroRequest> getItens() {
		return itens;
	}

	public void setItens(List<ItemRegistroRequest> itens) {
		this.itens = itens;
	}
}
