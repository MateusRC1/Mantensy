package br.com.autocare.autocare.entity;

import java.time.LocalDateTime;

import br.com.autocare.autocare.enums.OrigemRegistro;
import br.com.autocare.autocare.enums.StatusRegistroVeiculo;
import br.com.autocare.autocare.enums.TipoRegistro;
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
@Table(name = "registro_veiculo")
public class RegistroVeiculo {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "veiculo_id", nullable = false)
	private Veiculo veiculo;

	@ManyToOne(optional = false)
	@JoinColumn(name = "usuario_registrador_id", nullable = false)
	private Usuario usuarioRegistrador;

	@ManyToOne
	@JoinColumn(name = "empresa_id")
	private Empresa empresa;

	@ManyToOne
	@JoinColumn(name = "proprietario_no_envio_id")
	private Usuario proprietarioNoEnvio;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoRegistro tipo;

	@Column(nullable = false)
	private LocalDateTime data;

	@Column(nullable = false)
	private Integer quilometragem;

	@Column(name = "valor_total")
	private Double valorTotal;

	private String observacao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private OrigemRegistro origem;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, columnDefinition = "varchar(255) default 'APROVADO'")
	private StatusRegistroVeiculo status;

	@Column(name = "data_resposta_proprietario")
	private LocalDateTime dataRespostaProprietario;

	public RegistroVeiculo() {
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

	public Usuario getUsuarioRegistrador() {
		return usuarioRegistrador;
	}

	public void setUsuarioRegistrador(Usuario usuarioRegistrador) {
		this.usuarioRegistrador = usuarioRegistrador;
	}

	public Empresa getEmpresa() {
		return empresa;
	}

	public void setEmpresa(Empresa empresa) {
		this.empresa = empresa;
	}

	public Usuario getProprietarioNoEnvio() {
		return proprietarioNoEnvio;
	}

	public void setProprietarioNoEnvio(Usuario proprietarioNoEnvio) {
		this.proprietarioNoEnvio = proprietarioNoEnvio;
	}

	public TipoRegistro getTipo() {
		return tipo;
	}

	public void setTipo(TipoRegistro tipo) {
		this.tipo = tipo;
	}

	public LocalDateTime getData() {
		return data;
	}

	public void setData(LocalDateTime data) {
		this.data = data;
	}

	public Integer getQuilometragem() {
		return quilometragem;
	}

	public void setQuilometragem(Integer quilometragem) {
		this.quilometragem = quilometragem;
	}

	public Double getValorTotal() {
		return valorTotal;
	}

	public void setValorTotal(Double valorTotal) {
		this.valorTotal = valorTotal;
	}

	public String getObservacao() {
		return observacao;
	}

	public void setObservacao(String observacao) {
		this.observacao = observacao;
	}

	public OrigemRegistro getOrigem() {
		return origem;
	}

	public void setOrigem(OrigemRegistro origem) {
		this.origem = origem;
	}

	public StatusRegistroVeiculo getStatus() {
		return status;
	}

	public void setStatus(StatusRegistroVeiculo status) {
		this.status = status;
	}

	public LocalDateTime getDataRespostaProprietario() {
		return dataRespostaProprietario;
	}

	public void setDataRespostaProprietario(LocalDateTime dataRespostaProprietario) {
		this.dataRespostaProprietario = dataRespostaProprietario;
	}
}
