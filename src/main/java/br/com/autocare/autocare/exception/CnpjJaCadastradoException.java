package br.com.autocare.autocare.exception;

public class CnpjJaCadastradoException extends RuntimeException {

	public CnpjJaCadastradoException() {
		super("O CNPJ informado já está cadastrado");
	}
}
