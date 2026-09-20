package br.com.autocare.autocare.dto;

public class EmpresaResponse {

	private final Long id;
	private final Long usuarioId;
	private final String razaoSocial;
	private final String nomeFantasia;
	private final String cnpj;
	private final String telefone;

	public EmpresaResponse(Long id, Long usuarioId, String razaoSocial, String nomeFantasia, String cnpj,
			String telefone) {
		this.id = id;
		this.usuarioId = usuarioId;
		this.razaoSocial = razaoSocial;
		this.nomeFantasia = nomeFantasia;
		this.cnpj = cnpj;
		this.telefone = telefone;
	}

	public Long getId() {
		return id;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getRazaoSocial() {
		return razaoSocial;
	}

	public String getNomeFantasia() {
		return nomeFantasia;
	}

	public String getCnpj() {
		return cnpj;
	}

	public String getTelefone() {
		return telefone;
	}
}
