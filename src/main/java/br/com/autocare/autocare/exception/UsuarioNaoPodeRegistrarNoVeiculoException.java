package br.com.autocare.autocare.exception;

public class UsuarioNaoPodeRegistrarNoVeiculoException extends RuntimeException {

	public UsuarioNaoPodeRegistrarNoVeiculoException(Long usuarioId, Long veiculoId) {
		super("O usuário de id " + usuarioId + " não pode registrar no veículo de id " + veiculoId);
	}
}
