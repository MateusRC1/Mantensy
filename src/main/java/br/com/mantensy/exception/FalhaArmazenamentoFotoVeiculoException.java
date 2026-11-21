package br.com.mantensy.exception;

public class FalhaArmazenamentoFotoVeiculoException extends RuntimeException {

	public FalhaArmazenamentoFotoVeiculoException() {
		super("Não foi possível processar a foto do veículo.");
	}

	public FalhaArmazenamentoFotoVeiculoException(Throwable causa) {
		super("Não foi possível processar a foto do veículo.", causa);
	}
}
