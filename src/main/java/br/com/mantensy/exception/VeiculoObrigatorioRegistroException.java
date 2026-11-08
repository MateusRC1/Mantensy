package br.com.mantensy.exception;

public class VeiculoObrigatorioRegistroException extends RuntimeException {

	public VeiculoObrigatorioRegistroException() {
		super("O veículo é obrigatório.");
	}
}
