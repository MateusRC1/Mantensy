package br.com.mantensy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "estado_polling_telegram")
public class EstadoPollingTelegram {

	@Id
	private Long id;

	@Column(name = "ultimo_update_id", nullable = false)
	private Long ultimoUpdateId;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getUltimoUpdateId() {
		return ultimoUpdateId;
	}

	public void setUltimoUpdateId(Long ultimoUpdateId) {
		this.ultimoUpdateId = ultimoUpdateId;
	}
}
