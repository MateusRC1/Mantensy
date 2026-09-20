package br.com.autocare.autocare.exception;

public class EmpresaNaoEncontradaException extends RuntimeException {

	public EmpresaNaoEncontradaException(Long id) {
		super("Empresa não encontrada para o id " + id);
	}
}
