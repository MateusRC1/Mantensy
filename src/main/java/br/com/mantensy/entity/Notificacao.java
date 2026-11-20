package br.com.mantensy.entity;

import java.time.LocalDateTime;

import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "notificacao",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_notificacao_chave_idempotencia",
				columnNames = "chave_idempotencia"),
		indexes = {
				@Index(
						name = "idx_notificacao_processamento",
						columnList = "status,data_proxima_tentativa,data_criacao"),
				@Index(name = "idx_notificacao_usuario", columnList = "usuario_destinatario_id"),
				@Index(name = "idx_notificacao_alerta", columnList = "alerta_id")
		})
public class Notificacao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "usuario_destinatario_id", nullable = false)
	private Usuario usuarioDestinatario;

	@ManyToOne
	@JoinColumn(name = "alerta_id")
	private Alerta alerta;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 60)
	private EventoNotificacao evento;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private CanalNotificacao canal;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private StatusNotificacao status;

	@Column(name = "data_criacao", nullable = false)
	private LocalDateTime dataCriacao;

	@Column(name = "data_processamento")
	private LocalDateTime dataProcessamento;

	@Column(name = "data_envio")
	private LocalDateTime dataEnvio;

	@Column(name = "data_ultima_tentativa")
	private LocalDateTime dataUltimaTentativa;

	@Column(name = "data_proxima_tentativa")
	private LocalDateTime dataProximaTentativa;

	@Column(nullable = false)
	private Integer tentativas;

	@Column(name = "ultimo_erro", length = 500)
	private String ultimoErro;

	@Column(name = "chave_idempotencia", nullable = false, length = 255)
	private String chaveIdempotencia;

	@Column(length = 255)
	private String destino;

	public Notificacao() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Usuario getUsuarioDestinatario() {
		return usuarioDestinatario;
	}

	public void setUsuarioDestinatario(Usuario usuarioDestinatario) {
		this.usuarioDestinatario = usuarioDestinatario;
	}

	public Alerta getAlerta() {
		return alerta;
	}

	public void setAlerta(Alerta alerta) {
		this.alerta = alerta;
	}

	public EventoNotificacao getEvento() {
		return evento;
	}

	public void setEvento(EventoNotificacao evento) {
		this.evento = evento;
	}

	public CanalNotificacao getCanal() {
		return canal;
	}

	public void setCanal(CanalNotificacao canal) {
		this.canal = canal;
	}

	public StatusNotificacao getStatus() {
		return status;
	}

	public void setStatus(StatusNotificacao status) {
		this.status = status;
	}

	public LocalDateTime getDataCriacao() {
		return dataCriacao;
	}

	public void setDataCriacao(LocalDateTime dataCriacao) {
		this.dataCriacao = dataCriacao;
	}

	public LocalDateTime getDataProcessamento() {
		return dataProcessamento;
	}

	public void setDataProcessamento(LocalDateTime dataProcessamento) {
		this.dataProcessamento = dataProcessamento;
	}

	public LocalDateTime getDataEnvio() {
		return dataEnvio;
	}

	public void setDataEnvio(LocalDateTime dataEnvio) {
		this.dataEnvio = dataEnvio;
	}

	public LocalDateTime getDataUltimaTentativa() {
		return dataUltimaTentativa;
	}

	public void setDataUltimaTentativa(LocalDateTime dataUltimaTentativa) {
		this.dataUltimaTentativa = dataUltimaTentativa;
	}

	public LocalDateTime getDataProximaTentativa() {
		return dataProximaTentativa;
	}

	public void setDataProximaTentativa(LocalDateTime dataProximaTentativa) {
		this.dataProximaTentativa = dataProximaTentativa;
	}

	public Integer getTentativas() {
		return tentativas;
	}

	public void setTentativas(Integer tentativas) {
		this.tentativas = tentativas;
	}

	public String getUltimoErro() {
		return ultimoErro;
	}

	public void setUltimoErro(String ultimoErro) {
		this.ultimoErro = ultimoErro;
	}

	public String getChaveIdempotencia() {
		return chaveIdempotencia;
	}

	public void setChaveIdempotencia(String chaveIdempotencia) {
		this.chaveIdempotencia = chaveIdempotencia;
	}

	public String getDestino() {
		return destino;
	}

	public void setDestino(String destino) {
		this.destino = destino;
	}
}
