package br.com.autocare.autocare.dto;

import java.time.LocalDateTime;
import java.util.List;

import br.com.autocare.autocare.enums.OrigemRegistro;
import br.com.autocare.autocare.enums.TipoRegistro;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class RegistroVeiculoCadastroRequest {

	@NotNull(message = "O veículo é obrigatório")
	private Long veiculoId;

	@NotNull(message = "O usuário registrador é obrigatório")
	private Long usuarioRegistradorId;

	@NotNull(message = "O tipo de registro é obrigatório")
	private TipoRegistro tipo;

	@NotNull(message = "A data é obrigatória")
	private LocalDateTime data;

	@NotNull(message = "A quilometragem é obrigatória")
	@PositiveOrZero(message = "A quilometragem deve ser zero ou maior")
	private Integer quilometragem;

	@PositiveOrZero(message = "O valor total deve ser zero ou maior")
	private Double valorTotal;

	private String observacao;

	@NotNull(message = "A origem é obrigatória")
	private OrigemRegistro origem;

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

	public Long getUsuarioRegistradorId() {
		return usuarioRegistradorId;
	}

	public void setUsuarioRegistradorId(Long usuarioRegistradorId) {
		this.usuarioRegistradorId = usuarioRegistradorId;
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

	public Double getValorTotal() {
		return valorTotal;
	}

	public void setValorTotal(Double valorTotal) {
		this.valorTotal = valorTotal;
	}

	public String getObservacao() {
		return observacao;
	}

	public void setObservacao(String observacao) {
		this.observacao = observacao;
	}

	public OrigemRegistro getOrigem() {
		return origem;
	}

	public void setOrigem(OrigemRegistro origem) {
		this.origem = origem;
	}

	public List<ItemRegistroRequest> getItens() {
		return itens;
	}

	public void setItens(List<ItemRegistroRequest> itens) {
		this.itens = itens;
	}
}
