package br.com.mantensy.dto;

import org.hibernate.validator.constraints.br.CNPJ;

import jakarta.validation.constraints.NotBlank;

public class EmpresaAtualizacaoRequest {

	@NotBlank(message = "A razão social é obrigatória")
	private String razaoSocial;

	@NotBlank(message = "O nome fantasia é obrigatório")
	private String nomeFantasia;

	@NotBlank(message = "O CNPJ é obrigatório")
	@CNPJ(message = "CNPJ inválido")
	private String cnpj;

	@NotBlank(message = "O telefone é obrigatório")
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
