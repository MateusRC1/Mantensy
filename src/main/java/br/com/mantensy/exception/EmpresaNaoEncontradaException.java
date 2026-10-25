package br.com.mantensy.exception;

public class EmpresaNaoEncontradaException extends RuntimeException {

	public EmpresaNaoEncontradaException(Long id) {
		super("Empresa não encontrada para o id " + id);
	}
}
