package br.com.mantensy.dto;

import org.hibernate.validator.constraints.br.CNPJ;

import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.service.NormalizadorEmail;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CadastroPublicoRequest {

	@NotBlank(message = "O nome é obrigatório")
	private String nome;

	@NotBlank(message = "O email é obrigatório")
	@Email(message = "O email deve possuir um formato válido")
	private String email;

	@NotBlank(message = "A senha é obrigatória")
	@Size(min = 6, message = "A senha deve possuir pelo menos 6 caracteres")
	private String senha;

	@NotBlank(message = "A confirmação da senha é obrigatória")
	private String confirmacaoSenha;

	@NotNull(message = "O tipo de usuário é obrigatório")
	private TipoUsuario tipoUsuario;

	private String razaoSocial;
	private String nomeFantasia;

	@CNPJ(message = "CNPJ inválido")
	private String cnpj;

	private String telefone;

	public CadastroPublicoRequest() {
	}

	@AssertTrue(message = "Razão social, nome fantasia, CNPJ e telefone são obrigatórios para empresas")
	public boolean isDadosEmpresaValidos() {
		if (tipoUsuario != TipoUsuario.EMPRESA) {
			return true;
		}

		return possuiTexto(razaoSocial)
				&& possuiTexto(nomeFantasia)
				&& possuiTexto(cnpj)
				&& possuiTexto(telefone);
	}

	private boolean possuiTexto(String valor) {
		return valor != null && !valor.isBlank();
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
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

	public String getConfirmacaoSenha() {
		return confirmacaoSenha;
	}

	public void setConfirmacaoSenha(String confirmacaoSenha) {
		this.confirmacaoSenha = confirmacaoSenha;
	}

	public TipoUsuario getTipoUsuario() {
		return tipoUsuario;
	}

	public void setTipoUsuario(TipoUsuario tipoUsuario) {
		this.tipoUsuario = tipoUsuario;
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
