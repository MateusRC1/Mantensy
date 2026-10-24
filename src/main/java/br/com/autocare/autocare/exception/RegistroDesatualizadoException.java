package br.com.autocare.autocare.exception;

public class RegistroDesatualizadoException extends RuntimeException {

	public RegistroDesatualizadoException() {
		super("A quilometragem do registro está desatualizada em relação ao veículo.");
	}
}
