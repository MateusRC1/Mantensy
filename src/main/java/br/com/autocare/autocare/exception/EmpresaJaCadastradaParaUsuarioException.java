package br.com.autocare.autocare.exception;

public class EmpresaJaCadastradaParaUsuarioException extends RuntimeException {

	public EmpresaJaCadastradaParaUsuarioException(Long usuarioId) {
		super("Já existe uma empresa cadastrada para o usuário de id " + usuarioId);
	}
}
