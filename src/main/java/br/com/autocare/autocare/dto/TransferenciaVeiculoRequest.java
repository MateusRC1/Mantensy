package br.com.autocare.autocare.dto;

import br.com.autocare.autocare.service.NormalizadorEmail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class TransferenciaVeiculoRequest {

	@NotNull(message = "O veículo é obrigatório")
	private Long veiculoId;

	@NotBlank(message = "O e-mail do destinatário é obrigatório")
	@Email(message = "O e-mail do destinatário deve ser válido")
	private String emailDestinatario;

	@NotBlank(message = "A senha do solicitante é obrigatória")
	private String senhaSolicitante;

	public TransferenciaVeiculoRequest() {
	}

	public Long getVeiculoId() {
		return veiculoId;
	}

	public void setVeiculoId(Long veiculoId) {
		this.veiculoId = veiculoId;
	}

	public String getEmailDestinatario() {
		return emailDestinatario;
	}

	public void setEmailDestinatario(String emailDestinatario) {
		this.emailDestinatario = NormalizadorEmail.normalizar(emailDestinatario);
	}

	public String getSenhaSolicitante() {
		return senhaSolicitante;
	}

	public void setSenhaSolicitante(String senhaSolicitante) {
		this.senhaSolicitante = senhaSolicitante;
	}
}
