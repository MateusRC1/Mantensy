package br.com.mantensy.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "item_registro", indexes = {
		@Index(name = "idx_item_registro_data_limite", columnList = "data_limite")
})
public class ItemRegistro {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "registro_id", nullable = false)
	private RegistroVeiculo registro;

	@Column(name = "nome_item", nullable = false)
	private String nomeItem;

	@Column(nullable = false)
	private Double quantidade;

	@Column(name = "valor_unitario", nullable = false)
	private Double valorUnitario;

	@Column(name = "intervalo_km")
	private Integer intervaloKm;

	@Column(name = "intervalo_meses")
	private Integer intervaloMeses;

	@Column(name = "quilometragem_limite")
	private Integer quilometragemLimite;

	@Column(name = "data_limite")
	private LocalDate dataLimite;

	public ItemRegistro() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public RegistroVeiculo getRegistro() {
		return registro;
	}

	public void setRegistro(RegistroVeiculo registro) {
		this.registro = registro;
	}

	public String getNomeItem() {
		return nomeItem;
	}

	public void setNomeItem(String nomeItem) {
		this.nomeItem = nomeItem;
	}

	public Double getQuantidade() {
		return quantidade;
	}

	public void setQuantidade(Double quantidade) {
		this.quantidade = quantidade;
	}

	public Double getValorUnitario() {
		return valorUnitario;
	}

	public void setValorUnitario(Double valorUnitario) {
		this.valorUnitario = valorUnitario;
	}

	public Integer getIntervaloKm() {
		return intervaloKm;
	}

	public void setIntervaloKm(Integer intervaloKm) {
		this.intervaloKm = intervaloKm;
	}

	public Integer getIntervaloMeses() {
		return intervaloMeses;
	}

	public void setIntervaloMeses(Integer intervaloMeses) {
		this.intervaloMeses = intervaloMeses;
	}

	public Integer getQuilometragemLimite() {
		return quilometragemLimite;
	}

	public void setQuilometragemLimite(Integer quilometragemLimite) {
		this.quilometragemLimite = quilometragemLimite;
	}

	public LocalDate getDataLimite() {
		return dataLimite;
	}

	public void setDataLimite(LocalDate dataLimite) {
		this.dataLimite = dataLimite;
	}
}
