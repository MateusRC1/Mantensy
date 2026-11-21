package br.com.mantensy.entity;

import java.time.LocalDateTime;

import br.com.mantensy.enums.TipoUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario", check = {
		@CheckConstraint(name = "ck_usuario_telegram_proprietario",
				constraint = "telegram_chat_id is null or tipo_usuario = 'PROPRIETARIO'"),
		@CheckConstraint(name = "ck_usuario_telegram_estado", constraint = """
				(telegram_chat_id is null and (
					(telegram_data_vinculo is null and telegram_data_desvinculo is null)
					or (telegram_data_vinculo is not null and telegram_data_desvinculo is not null)
				))
				or (telegram_chat_id is not null and telegram_data_vinculo is not null
					and telegram_data_desvinculo is null)
				""")
})
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 255)
	private String nome;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(name = "senha_hash", nullable = false)
	private String senhaHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_usuario", nullable = false)
	private TipoUsuario tipoUsuario;

	@Column(nullable = false)
	private Boolean ativo;

	@Column(name = "email_verificado")
	private Boolean emailVerificado;

	@Column(name = "email_pendente")
	private String emailPendente;

	@Column(name = "telegram_chat_id", unique = true, length = 30)
	private String telegramChatId;

	@Column(name = "telegram_data_vinculo")
	private LocalDateTime telegramDataVinculo;

	@Column(name = "telegram_data_desvinculo")
	private LocalDateTime telegramDataDesvinculo;

	public Usuario() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getSenhaHash() {
		return senhaHash;
	}

	public void setSenhaHash(String senhaHash) {
		this.senhaHash = senhaHash;
	}

	public TipoUsuario getTipoUsuario() {
		return tipoUsuario;
	}

	public void setTipoUsuario(TipoUsuario tipoUsuario) {
		this.tipoUsuario = tipoUsuario;
	}

	public Boolean getAtivo() {
		return ativo;
	}

	public void setAtivo(Boolean ativo) {
		this.ativo = ativo;
	}

	public Boolean getEmailVerificado() {
		return emailVerificado;
	}

	public void setEmailVerificado(Boolean emailVerificado) {
		this.emailVerificado = emailVerificado;
	}

	public boolean isEmailEfetivamenteVerificado() {
		return !Boolean.FALSE.equals(emailVerificado);
	}

	public String getEmailPendente() {
		return emailPendente;
	}

	public void setEmailPendente(String emailPendente) {
		this.emailPendente = emailPendente;
	}

	public String getTelegramChatId() {
		return telegramChatId;
	}

	public void setTelegramChatId(String telegramChatId) {
		this.telegramChatId = telegramChatId;
	}

	public LocalDateTime getTelegramDataVinculo() {
		return telegramDataVinculo;
	}

	public void setTelegramDataVinculo(LocalDateTime telegramDataVinculo) {
		this.telegramDataVinculo = telegramDataVinculo;
	}

	public LocalDateTime getTelegramDataDesvinculo() {
		return telegramDataDesvinculo;
	}

	public void setTelegramDataDesvinculo(LocalDateTime telegramDataDesvinculo) {
		this.telegramDataDesvinculo = telegramDataDesvinculo;
	}
}
