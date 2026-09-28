package br.com.autocare.autocare.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.com.autocare.autocare.enums.MotivoAlerta;
import br.com.autocare.autocare.enums.StatusAlerta;
import br.com.autocare.autocare.enums.TipoAlerta;

public class AlertaResponse {

	private final Long id;
	private final Long veiculoId;
	private final Long itemOrigemId;
	private final String nomeItem;
	private final TipoAlerta tipo;
	private final StatusAlerta status;
	private final MotivoAlerta motivo;
	private final LocalDateTime dataGeracao;
	private final Integer quilometragemLimite;
	private final LocalDate dataLimite;

	public AlertaResponse(Long id, Long veiculoId, Long itemOrigemId, String nomeItem,
			TipoAlerta tipo, StatusAlerta status, MotivoAlerta motivo,
			LocalDateTime dataGeracao, Integer quilometragemLimite, LocalDate dataLimite) {
		this.id = id;
		this.veiculoId = veiculoId;
		this.itemOrigemId = itemOrigemId;
		this.nomeItem = nomeItem;
		this.tipo = tipo;
		this.status = status;
		this.motivo = motivo;
		this.dataGeracao = dataGeracao;
		this.quilometragemLimite = quilometragemLimite;
		this.dataLimite = dataLimite;
	}

	public Long getId() {
		return id;
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public Long getItemOrigemId() {
		return itemOrigemId;
	}

	public String getNomeItem() {
		return nomeItem;
	}

	public TipoAlerta getTipo() {
		return tipo;
	}

	public StatusAlerta getStatus() {
		return status;
	}

	public MotivoAlerta getMotivo() {
		return motivo;
	}

	public LocalDateTime getDataGeracao() {
		return dataGeracao;
	}

	public Integer getQuilometragemLimite() {
		return quilometragemLimite;
	}

	public LocalDate getDataLimite() {
		return dataLimite;
	}
}
