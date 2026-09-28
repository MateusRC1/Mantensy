package br.com.autocare.autocare.dto;

import java.time.LocalDateTime;

import br.com.autocare.autocare.enums.StatusTransferencia;

public class TransferenciaVeiculoResponse {

	private final Long id;
	private final Long veiculoId;
	private final String placaVeiculo;
	private final Long solicitanteId;
	private final String nomeSolicitante;
	private final Long destinatarioId;
	private final String nomeDestinatario;
	private final LocalDateTime dataSolicitacao;
	private final LocalDateTime dataResposta;
	private final StatusTransferencia status;

	public TransferenciaVeiculoResponse(Long id, Long veiculoId, String placaVeiculo,
			Long solicitanteId, String nomeSolicitante, Long destinatarioId,
			String nomeDestinatario, LocalDateTime dataSolicitacao,
			LocalDateTime dataResposta, StatusTransferencia status) {
		this.id = id;
		this.veiculoId = veiculoId;
		this.placaVeiculo = placaVeiculo;
		this.solicitanteId = solicitanteId;
		this.nomeSolicitante = nomeSolicitante;
		this.destinatarioId = destinatarioId;
		this.nomeDestinatario = nomeDestinatario;
		this.dataSolicitacao = dataSolicitacao;
		this.dataResposta = dataResposta;
		this.status = status;
	}

	public Long getId() {
		return id;
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public String getPlacaVeiculo() {
		return placaVeiculo;
	}

	public Long getSolicitanteId() {
		return solicitanteId;
	}

	public String getNomeSolicitante() {
		return nomeSolicitante;
	}

	public Long getDestinatarioId() {
		return destinatarioId;
	}

	public String getNomeDestinatario() {
		return nomeDestinatario;
	}

	public LocalDateTime getDataSolicitacao() {
		return dataSolicitacao;
	}

	public LocalDateTime getDataResposta() {
		return dataResposta;
	}

	public StatusTransferencia getStatus() {
		return status;
	}
}
