package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotBlank;

public class EmpresaAtualizacaoRequest {

	@NotBlank(message = "A razão social é obrigatória")
	private String razaoSocial;

	private String nomeFantasia;
	private String telefone;

	public EmpresaAtualizacaoRequest() {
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

	public String getTelefone() {
		return telefone;
	}

	public void setTelefone(String telefone) {
		this.telefone = telefone;
	}
}
