package br.com.autocare.autocare.exception;

public class UsuarioNaoAutorizadoNaTransferenciaException extends RuntimeException {

	public UsuarioNaoAutorizadoNaTransferenciaException(Long usuarioId, Long transferenciaId) {
		super("O usuário de id " + usuarioId
				+ " não está autorizado a alterar a transferência de id " + transferenciaId);
	}
}
