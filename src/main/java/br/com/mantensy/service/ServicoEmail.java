package br.com.mantensy.service;

import java.util.List;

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

	void enviarResumoAlertas(
			String emailDestinatario,
			String nomeDestinatario,
			List<DadosEmailAlerta> alertas);
}
