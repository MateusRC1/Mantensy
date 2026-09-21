package br.com.autocare.autocare.exception;

public class EmpresaNaoEncontradaParaUsuarioException extends RuntimeException {

	public EmpresaNaoEncontradaParaUsuarioException(Long usuarioId) {
		super("Empresa não encontrada para o usuário de id " + usuarioId);
	}
}
