package br.com.mantensy.service;

public interface ServicoEmail {

	void enviarConfirmacaoCadastro(
			String emailDestinatario,
			String nomeDestinatario,
			String token,
			long validadeHoras);
}
