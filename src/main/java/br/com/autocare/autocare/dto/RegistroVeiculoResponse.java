package br.com.autocare.autocare.dto;

import java.time.LocalDateTime;
import java.util.List;

import br.com.autocare.autocare.enums.OrigemRegistro;
import br.com.autocare.autocare.enums.TipoRegistro;

public class RegistroVeiculoResponse {

	private final Long id;
	private final Long veiculoId;
	private final Long usuarioRegistradorId;
	private final Long empresaId;
	private final TipoRegistro tipo;
	private final LocalDateTime data;
	private final Integer quilometragem;
	private final Double valorTotal;
	private final String observacao;
	private final OrigemRegistro origem;
	private final List<ItemRegistroResponse> itens;

	public RegistroVeiculoResponse(Long id, Long veiculoId, Long usuarioRegistradorId, Long empresaId,
			TipoRegistro tipo, LocalDateTime data, Integer quilometragem, Double valorTotal,
			String observacao, OrigemRegistro origem, List<ItemRegistroResponse> itens) {
		this.id = id;
		this.veiculoId = veiculoId;
		this.usuarioRegistradorId = usuarioRegistradorId;
		this.empresaId = empresaId;
		this.tipo = tipo;
		this.data = data;
		this.quilometragem = quilometragem;
		this.valorTotal = valorTotal;
		this.observacao = observacao;
		this.origem = origem;
		this.itens = itens;
	}

	public Long getId() {
		return id;
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public Long getUsuarioRegistradorId() {
		return usuarioRegistradorId;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public TipoRegistro getTipo() {
		return tipo;
	}

	public LocalDateTime getData() {
		return data;
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public Double getValorTotal() {
		return valorTotal;
	}

	public String getObservacao() {
		return observacao;
	}

	public OrigemRegistro getOrigem() {
		return origem;
	}

	public List<ItemRegistroResponse> getItens() {
		return itens;
	}
}
