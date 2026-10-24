package br.com.autocare.autocare.dto;

import br.com.autocare.autocare.service.NormalizadorEmail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class AlteracaoEmailRequest {

	@NotBlank(message = "O novo e-mail é obrigatório")
	@Email(message = "O novo e-mail deve possuir um formato válido")
	private String novoEmail;

	@NotBlank(message = "A senha atual é obrigatória")
	private String senhaAtual;

	public AlteracaoEmailRequest() {
	}

	public String getNovoEmail() {
		return novoEmail;
	}

	public void setNovoEmail(String novoEmail) {
		this.novoEmail = NormalizadorEmail.normalizar(novoEmail);
	}

	public String getSenhaAtual() {
		return senhaAtual;
	}

	public void setSenhaAtual(String senhaAtual) {
		this.senhaAtual = senhaAtual;
	}
}
