package br.com.mantensy.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "integracao_telegram", uniqueConstraints = {
		@UniqueConstraint(name = "uk_integracao_telegram_usuario", columnNames = "usuario_id"),
		@UniqueConstraint(name = "uk_integracao_telegram_chat", columnNames = "chat_id")
})
public class IntegracaoTelegram {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Column(name = "chat_id", length = 30)
	private String chatId;

	@Column(nullable = false)
	private Boolean ativo;

	@Column(name = "data_vinculo", nullable = false)
	private LocalDateTime dataVinculo;

	@Column(name = "data_desvinculo")
	private LocalDateTime dataDesvinculo;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public String getChatId() {
		return chatId;
	}

	public void setChatId(String chatId) {
		this.chatId = chatId;
	}

	public Boolean getAtivo() {
		return ativo;
	}

	public void setAtivo(Boolean ativo) {
		this.ativo = ativo;
	}

	public LocalDateTime getDataVinculo() {
		return dataVinculo;
	}

	public void setDataVinculo(LocalDateTime dataVinculo) {
		this.dataVinculo = dataVinculo;
	}

	public LocalDateTime getDataDesvinculo() {
		return dataDesvinculo;
	}

	public void setDataDesvinculo(LocalDateTime dataDesvinculo) {
		this.dataDesvinculo = dataDesvinculo;
	}
}
