package br.com.mantensy.exception;

public class FotoVeiculoNaoEncontradaException extends RuntimeException {

	public FotoVeiculoNaoEncontradaException() {
		super("O veículo não possui uma foto disponível.");
	}
}
