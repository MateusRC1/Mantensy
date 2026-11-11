package br.com.mantensy.dto;

public class CadastroPublicoResponse {

	private final UsuarioResponse usuario;
	private final EmpresaResponse empresa;

	public CadastroPublicoResponse(UsuarioResponse usuario, EmpresaResponse empresa) {
		this.usuario = usuario;
		this.empresa = empresa;
	}

	public UsuarioResponse getUsuario() {
		return usuario;
	}

	public EmpresaResponse getEmpresa() {
		return empresa;
	}
}
