package br.com.mantensy.entity;

import java.time.LocalDateTime;

import br.com.mantensy.enums.FinalidadeTokenUsuario;
import jakarta.persistence.CheckConstraint;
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
@Table(
		name = "token_usuario",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_token_usuario_hash",
				columnNames = "token_hash"),
		indexes = {
				@Index(name = "idx_token_usuario_usuario", columnList = "usuario_id"),
				@Index(
						name = "idx_token_usuario_pendente",
						columnList = "usuario_id,finalidade,data_utilizacao,data_revogacao,data_expiracao")
		},
		check = {
				@CheckConstraint(name = "ck_token_usuario_hash",
						constraint = "token_hash ~ '^[0-9a-f]{64}$'"),
				@CheckConstraint(name = "ck_token_usuario_finalidade", constraint = """
						finalidade in ('CONFIRMACAO_CADASTRO', 'CONFIRMACAO_ALTERACAO_EMAIL', 'VINCULO_TELEGRAM')
						"""),
				@CheckConstraint(name = "ck_token_usuario_email_destino", constraint = """
						(finalidade in ('CONFIRMACAO_CADASTRO', 'CONFIRMACAO_ALTERACAO_EMAIL')
							and (email_destino is not null
								or data_utilizacao is not null
								or data_revogacao is not null))
						or (finalidade = 'VINCULO_TELEGRAM' and email_destino is null)
						"""),
				@CheckConstraint(name = "ck_token_usuario_estado",
						constraint = "data_utilizacao is null or data_revogacao is null")
		})
public class TokenUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Column(name = "token_hash", nullable = false, length = 64)
	private String tokenHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private FinalidadeTokenUsuario finalidade;

	@Column(name = "email_destino", length = 255)
	private String emailDestino;

	@Column(name = "data_criacao", nullable = false)
	private LocalDateTime dataCriacao;

	@Column(name = "data_expiracao", nullable = false)
	private LocalDateTime dataExpiracao;

	@Column(name = "data_utilizacao")
	private LocalDateTime dataUtilizacao;

	@Column(name = "data_revogacao")
	private LocalDateTime dataRevogacao;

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

	public String getTokenHash() {
		return tokenHash;
	}

	public void setTokenHash(String tokenHash) {
		this.tokenHash = tokenHash;
	}

	public FinalidadeTokenUsuario getFinalidade() {
		return finalidade;
	}

	public void setFinalidade(FinalidadeTokenUsuario finalidade) {
		this.finalidade = finalidade;
	}

	public String getEmailDestino() {
		return emailDestino;
	}

	public void setEmailDestino(String emailDestino) {
		this.emailDestino = emailDestino;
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
}
