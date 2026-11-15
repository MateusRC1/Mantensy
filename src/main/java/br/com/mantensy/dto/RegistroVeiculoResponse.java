package br.com.mantensy.dto;

import java.time.LocalDateTime;
import java.util.List;

import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;

public class RegistroVeiculoResponse {

	private final Long id;
	private final Long veiculoId;
	private final String marcaVeiculo;
	private final String modeloVeiculo;
	private final String placaVeiculo;
	private final Long usuarioRegistradorId;
	private final Long empresaId;
	private final String nomeFantasiaEmpresa;
	private final TipoRegistro tipo;
	private final LocalDateTime data;
	private final Integer quilometragem;
	private final Double valorTotal;
	private final String observacao;
	private final OrigemRegistro origem;
	private final StatusRegistroVeiculo status;
	private final LocalDateTime dataRespostaProprietario;
	private final List<ItemRegistroResponse> itens;

	public RegistroVeiculoResponse(Long id, Long veiculoId, String marcaVeiculo,
			String modeloVeiculo, String placaVeiculo,
			Long usuarioRegistradorId, Long empresaId,
			String nomeFantasiaEmpresa,
			TipoRegistro tipo, LocalDateTime data, Integer quilometragem, Double valorTotal,
			String observacao, OrigemRegistro origem, StatusRegistroVeiculo status,
			LocalDateTime dataRespostaProprietario, List<ItemRegistroResponse> itens) {
		this.id = id;
		this.veiculoId = veiculoId;
		this.marcaVeiculo = marcaVeiculo;
		this.modeloVeiculo = modeloVeiculo;
		this.placaVeiculo = placaVeiculo;
		this.usuarioRegistradorId = usuarioRegistradorId;
		this.empresaId = empresaId;
		this.nomeFantasiaEmpresa = nomeFantasiaEmpresa;
		this.tipo = tipo;
		this.data = data;
		this.quilometragem = quilometragem;
		this.valorTotal = valorTotal;
		this.observacao = observacao;
		this.origem = origem;
		this.status = status;
		this.dataRespostaProprietario = dataRespostaProprietario;
		this.itens = itens;
	}

	public Long getId() {
		return id;
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public String getMarcaVeiculo() {
		return marcaVeiculo;
	}

	public String getModeloVeiculo() {
		return modeloVeiculo;
	}

	public String getPlacaVeiculo() {
		return placaVeiculo;
	}

	public Long getUsuarioRegistradorId() {
		return usuarioRegistradorId;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public String getNomeFantasiaEmpresa() {
		return nomeFantasiaEmpresa;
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

	public StatusRegistroVeiculo getStatus() {
		return status;
	}

	public LocalDateTime getDataRespostaProprietario() {
		return dataRespostaProprietario;
	}

	public List<ItemRegistroResponse> getItens() {
		return itens;
	}
}
