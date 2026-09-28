package br.com.autocare.autocare.entity;

import java.time.LocalDateTime;

import br.com.autocare.autocare.enums.OrigemQuilometragem;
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
@Table(name = "registro_quilometragem")
public class RegistroQuilometragem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "veiculo_id", nullable = false)
	private Veiculo veiculo;

	@Column(nullable = false)
	private Integer quilometragem;

	@Column(name = "data_registro", nullable = false)
	private LocalDateTime dataRegistro;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private OrigemQuilometragem origem;

	public RegistroQuilometragem() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Veiculo getVeiculo() {
		return veiculo;
	}

	public void setVeiculo(Veiculo veiculo) {
		this.veiculo = veiculo;
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public void setQuilometragem(Integer quilometragem) {
		this.quilometragem = quilometragem;
	}

	public LocalDateTime getDataRegistro() {
		return dataRegistro;
	}

	public void setDataRegistro(LocalDateTime dataRegistro) {
		this.dataRegistro = dataRegistro;
	}

	public OrigemQuilometragem getOrigem() {
		return origem;
	}

	public void setOrigem(OrigemQuilometragem origem) {
		this.origem = origem;
	}
}
