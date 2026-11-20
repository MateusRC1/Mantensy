package br.com.mantensy.dto;

import br.com.mantensy.enums.TipoUsuario;

public class UsuarioAutenticadoResponse {

	private final Long id;
	private final String nome;
	private final String email;
	private final String emailPendente;
	private final TipoUsuario tipoUsuario;

	public UsuarioAutenticadoResponse(Long id, String nome, String email, TipoUsuario tipoUsuario) {
		this(id, nome, email, null, tipoUsuario);
	}

	public UsuarioAutenticadoResponse(
			Long id,
			String nome,
			String email,
			String emailPendente,
			TipoUsuario tipoUsuario) {
		this.id = id;
		this.nome = nome;
		this.email = email;
		this.emailPendente = emailPendente;
		this.tipoUsuario = tipoUsuario;
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public String getEmail() {
		return email;
	}

	public String getEmailPendente() {
		return emailPendente;
	}

	public TipoUsuario getTipoUsuario() {
		return tipoUsuario;
	}
}
