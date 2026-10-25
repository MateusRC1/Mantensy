package br.com.mantensy.exception;

public class EmpresaJaCadastradaParaUsuarioException extends RuntimeException {

	public EmpresaJaCadastradaParaUsuarioException(Long usuarioId) {
		super("Já existe uma empresa cadastrada para o usuário de id " + usuarioId);
	}
}
