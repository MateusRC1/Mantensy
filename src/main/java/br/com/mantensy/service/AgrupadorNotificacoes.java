package br.com.mantensy.service;

import java.util.List;

import org.springframework.stereotype.Component;

import br.com.mantensy.entity.Notificacao;

@Component
public class AgrupadorNotificacoes {

	public LoteNotificacao criarLote(List<Notificacao> notificacoes) {
		if (notificacoes == null || notificacoes.isEmpty()) {
			throw new IllegalArgumentException("Não é possível criar um lote vazio.");
		}
		Notificacao primeira = notificacoes.getFirst();
		return new LoteNotificacao(
				primeira.getUsuarioDestinatario(),
				primeira.getCanal(),
				notificacoes);
	}
}
