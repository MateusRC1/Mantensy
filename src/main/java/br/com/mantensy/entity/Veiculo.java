package br.com.mantensy.entity;

import br.com.mantensy.enums.TipoCombustivel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "veiculo")
public class Veiculo {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String placa;

	@Column(nullable = false)
	private String marca;

	@Column(nullable = false)
	private String modelo;

	private Integer ano;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_combustivel")
	private TipoCombustivel tipoCombustivel;

	@Column(name = "quilometragem_atual", nullable = false)
	private Integer quilometragemAtual;

	@Column(name = "foto_arquivo", length = 255, unique = true)
	private String fotoArquivo;

	public Veiculo() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getPlaca() {
		return placa;
	}

	public void setPlaca(String placa) {
		this.placa = placa;
	}

	public String getMarca() {
		return marca;
	}

	public void setMarca(String marca) {
		this.marca = marca;
	}

	public String getModelo() {
		return modelo;
	}

	public void setModelo(String modelo) {
		this.modelo = modelo;
	}

	public Integer getAno() {
		return ano;
	}

	public void setAno(Integer ano) {
		this.ano = ano;
	}

	public TipoCombustivel getTipoCombustivel() {
		return tipoCombustivel;
	}

	public void setTipoCombustivel(TipoCombustivel tipoCombustivel) {
		this.tipoCombustivel = tipoCombustivel;
	}

	public Integer getQuilometragemAtual() {
		return quilometragemAtual;
	}

	public void setQuilometragemAtual(Integer quilometragemAtual) {
		this.quilometragemAtual = quilometragemAtual;
	}

	public String getFotoArquivo() {
		return fotoArquivo;
	}

	public void setFotoArquivo(String fotoArquivo) {
		this.fotoArquivo = fotoArquivo;
	}
}
