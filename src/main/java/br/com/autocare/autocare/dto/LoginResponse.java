package br.com.autocare.autocare.dto;

public class LoginResponse {

	private final String token;
	private final String tipoToken;
	private final Long expiraEmSegundos;
	private final UsuarioAutenticadoResponse usuario;

	public LoginResponse(
			String token,
			String tipoToken,
			Long expiraEmSegundos,
			UsuarioAutenticadoResponse usuario) {
		this.token = token;
		this.tipoToken = tipoToken;
		this.expiraEmSegundos = expiraEmSegundos;
		this.usuario = usuario;
	}

	public String getToken() {
		return token;
	}

	public String getTipoToken() {
		return tipoToken;
	}

	public Long getExpiraEmSegundos() {
		return expiraEmSegundos;
	}

	public UsuarioAutenticadoResponse getUsuario() {
		return usuario;
	}
}
