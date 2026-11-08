package br.com.mantensy.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "autorizacao_oficina", indexes = {
		@Index(name = "idx_autorizacao_oficina_veiculo", columnList = "veiculo_id"),
		@Index(name = "idx_autorizacao_oficina_validade", columnList = "data_utilizacao,data_revogacao,data_expiracao")
})
public class AutorizacaoOficina {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "veiculo_id", nullable = false)
	private Veiculo veiculo;

	@ManyToOne(optional = false)
	@JoinColumn(name = "proprietario_gerador_id", nullable = false)
	private Usuario proprietarioGerador;

	@Column(name = "codigo_hash", nullable = false, length = 60)
	private String codigoHash;

	@Column(name = "codigo_identificador", unique = true, length = 64)
	private String codigoIdentificador;

	@Column(name = "data_criacao", nullable = false)
	private LocalDateTime dataCriacao;

	@Column(name = "data_expiracao", nullable = false)
	private LocalDateTime dataExpiracao;

	@Column(name = "data_utilizacao")
	private LocalDateTime dataUtilizacao;

	@Column(name = "data_revogacao")
	private LocalDateTime dataRevogacao;

	@ManyToOne
	@JoinColumn(name = "empresa_utilizadora_id")
	private Empresa empresaUtilizadora;

	public AutorizacaoOficina() {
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

	public Usuario getProprietarioGerador() {
		return proprietarioGerador;
	}

	public void setProprietarioGerador(Usuario proprietarioGerador) {
		this.proprietarioGerador = proprietarioGerador;
	}

	public String getCodigoHash() {
		return codigoHash;
	}

	public void setCodigoHash(String codigoHash) {
		this.codigoHash = codigoHash;
	}

	public String getCodigoIdentificador() {
		return codigoIdentificador;
	}

	public void setCodigoIdentificador(String codigoIdentificador) {
		this.codigoIdentificador = codigoIdentificador;
	}

	public LocalDateTime getDataCriacao() {
		return dataCriacao;
	}

	public void setDataCriacao(LocalDateTime dataCriacao) {
		this.dataCriacao = dataCriacao;
	}

	public LocalDateTime getDataExpiracao() {
		return dataExpiracao;
	}

	public void setDataExpiracao(LocalDateTime dataExpiracao) {
		this.dataExpiracao = dataExpiracao;
	}

	public LocalDateTime getDataUtilizacao() {
		return dataUtilizacao;
	}

	public void setDataUtilizacao(LocalDateTime dataUtilizacao) {
		this.dataUtilizacao = dataUtilizacao;
	}

	public LocalDateTime getDataRevogacao() {
		return dataRevogacao;
	}

	public void setDataRevogacao(LocalDateTime dataRevogacao) {
		this.dataRevogacao = dataRevogacao;
	}

	public Empresa getEmpresaUtilizadora() {
		return empresaUtilizadora;
	}

	public void setEmpresaUtilizadora(Empresa empresaUtilizadora) {
		this.empresaUtilizadora = empresaUtilizadora;
	}
}
