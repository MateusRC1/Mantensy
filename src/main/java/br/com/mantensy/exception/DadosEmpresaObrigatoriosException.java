package br.com.mantensy.exception;

public class DadosEmpresaObrigatoriosException extends RuntimeException {

	public DadosEmpresaObrigatoriosException() {
		super("Razão social, nome fantasia, CNPJ e telefone são obrigatórios para empresas.");
	}
}
