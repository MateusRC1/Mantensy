package br.com.autocare.autocare.exception;

public class RegistroEmpresaProprietarioAlteradoException extends RuntimeException {

	public RegistroEmpresaProprietarioAlteradoException() {
		super("O proprietário atual do veículo é diferente do proprietário no envio do registro.");
	}
}
