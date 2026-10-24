package br.com.autocare.autocare.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "intencao_resolucao_alerta")
public class IntencaoResolucaoAlerta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "item_registro_id", nullable = false)
	private ItemRegistro itemRegistro;

	@ManyToOne(optional = false)
	@JoinColumn(name = "alerta_id", nullable = false)
	private Alerta alerta;

	public IntencaoResolucaoAlerta() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public ItemRegistro getItemRegistro() {
		return itemRegistro;
	}

	public void setItemRegistro(ItemRegistro itemRegistro) {
		this.itemRegistro = itemRegistro;
	}

	public Alerta getAlerta() {
		return alerta;
	}

	public void setAlerta(Alerta alerta) {
		this.alerta = alerta;
	}
}
