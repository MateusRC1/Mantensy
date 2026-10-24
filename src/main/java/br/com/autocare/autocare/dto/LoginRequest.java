package br.com.autocare.autocare.dto;

import br.com.autocare.autocare.service.NormalizadorEmail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LoginRequest {

	@NotBlank(message = "O email é obrigatório")
	@Email(message = "O email deve possuir um formato válido")
	private String email;

	@NotBlank(message = "A senha é obrigatória")
	private String senha;

	public LoginRequest() {
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = NormalizadorEmail.normalizar(email);
	}

	public String getSenha() {
		return senha;
	}

	public void setSenha(String senha) {
		this.senha = senha;
	}
}
