package br.com.mantensy.service;

public interface ServicoEmail {

	void enviarConfirmacaoCadastro(
			String emailDestinatario,
			String nomeDestinatario,
			String token,
			long validadeHoras);

	void enviarConfirmacaoAlteracaoEmail(
			String emailDestinatario,
			String nomeDestinatario,
			String token,
			long validadeHoras);

	void enviarAlertaProximo(DadosEmailAlerta dados);

	void enviarAlertaVencido(DadosEmailAlerta dados);
}
