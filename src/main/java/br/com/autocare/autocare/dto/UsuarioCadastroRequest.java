package br.com.autocare.autocare.dto;

import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.service.NormalizadorEmail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UsuarioCadastroRequest {

	@NotBlank(message = "O nome é obrigatório")
	private String nome;

	@NotBlank(message = "O email é obrigatório")
	@Email(message = "O email deve possuir um formato válido")
	private String email;

	@NotBlank(message = "A senha é obrigatória")
	@Size(min = 6, message = "A senha deve possuir pelo menos 6 caracteres")
	private String senha;

	@NotNull(message = "O tipo de usuário é obrigatório")
	private TipoUsuario tipoUsuario;

	public UsuarioCadastroRequest() {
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

	public TipoUsuario getTipoUsuario() {
		return tipoUsuario;
	}

	public void setTipoUsuario(TipoUsuario tipoUsuario) {
		this.tipoUsuario = tipoUsuario;
	}
}
