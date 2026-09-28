package br.com.autocare.autocare.entity;

import java.time.LocalDateTime;

import br.com.autocare.autocare.enums.MotivoAlerta;
import br.com.autocare.autocare.enums.StatusAlerta;
import br.com.autocare.autocare.enums.TipoAlerta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "alerta")
public class Alerta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "item_origem_id", nullable = false)
	private ItemRegistro itemOrigem;

	@ManyToOne
	@JoinColumn(name = "item_resolucao_id")
	private ItemRegistro itemResolucao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoAlerta tipo;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private StatusAlerta status;

	@Column(name = "data_geracao", nullable = false)
	private LocalDateTime dataGeracao;

	@Column(name = "data_resolucao")
	private LocalDateTime dataResolucao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MotivoAlerta motivo;

	public Alerta() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public ItemRegistro getItemOrigem() {
		return itemOrigem;
	}

	public void setItemOrigem(ItemRegistro itemOrigem) {
		this.itemOrigem = itemOrigem;
	}

	public ItemRegistro getItemResolucao() {
		return itemResolucao;
	}

	public void setItemResolucao(ItemRegistro itemResolucao) {
		this.itemResolucao = itemResolucao;
	}

	public TipoAlerta getTipo() {
		return tipo;
	}

	public void setTipo(TipoAlerta tipo) {
		this.tipo = tipo;
	}

	public StatusAlerta getStatus() {
		return status;
	}

	public void setStatus(StatusAlerta status) {
		this.status = status;
	}

	public LocalDateTime getDataGeracao() {
		return dataGeracao;
	}

	public void setDataGeracao(LocalDateTime dataGeracao) {
		this.dataGeracao = dataGeracao;
	}

	public LocalDateTime getDataResolucao() {
		return dataResolucao;
	}

	public void setDataResolucao(LocalDateTime dataResolucao) {
		this.dataResolucao = dataResolucao;
	}

	public MotivoAlerta getMotivo() {
		return motivo;
	}

	public void setMotivo(MotivoAlerta motivo) {
		this.motivo = motivo;
	}
}
