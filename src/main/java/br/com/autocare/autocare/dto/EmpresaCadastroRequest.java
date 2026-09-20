package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.br.CNPJ;

public class EmpresaCadastroRequest {

	@NotNull(message = "O usuário é obrigatório")
	private Long usuarioId;

	@NotBlank(message = "A razão social é obrigatória")
	private String razaoSocial;

	private String nomeFantasia;

	@NotBlank(message = "O CNPJ é obrigatório")
	@CNPJ(message = "CNPJ inválido")
	private String cnpj;

	private String telefone;

	public EmpresaCadastroRequest() {
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public void setUsuarioId(Long usuarioId) {
		this.usuarioId = usuarioId;
	}

	public String getRazaoSocial() {
		return razaoSocial;
	}

	public void setRazaoSocial(String razaoSocial) {
		this.razaoSocial = razaoSocial;
	}

	public String getNomeFantasia() {
		return nomeFantasia;
	}

	public void setNomeFantasia(String nomeFantasia) {
		this.nomeFantasia = nomeFantasia;
	}

	public String getCnpj() {
		return cnpj;
	}

	public void setCnpj(String cnpj) {
		this.cnpj = cnpj;
	}

	public String getTelefone() {
		return telefone;
	}

	public void setTelefone(String telefone) {
		this.telefone = telefone;
	}
}
