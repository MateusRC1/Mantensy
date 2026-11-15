package br.com.mantensy.exception;

public class ProdutoAbastecimentoInvalidoException extends RuntimeException {

	public ProdutoAbastecimentoInvalidoException() {
		super("Informe um combustível válido e compatível com o veículo.");
	}
}
