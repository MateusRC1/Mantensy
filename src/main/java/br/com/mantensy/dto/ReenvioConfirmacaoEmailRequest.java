package br.com.mantensy.dto;

import br.com.mantensy.service.NormalizadorEmail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class ReenvioConfirmacaoEmailRequest {

	@NotBlank(message = "O e-mail é obrigatório")
	@Email(message = "O e-mail deve possuir um formato válido")
	private String email;

	public ReenvioConfirmacaoEmailRequest() {
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = NormalizadorEmail.normalizar(email);
	}
}
