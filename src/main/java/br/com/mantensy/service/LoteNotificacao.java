package br.com.mantensy.service;

import java.util.List;
import java.util.Objects;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;

public record LoteNotificacao(
		Usuario usuarioDestinatario,
		CanalNotificacao canal,
		List<Notificacao> notificacoes) {

	public LoteNotificacao {
		Objects.requireNonNull(usuarioDestinatario, "O destinatário do lote é obrigatório.");
		Objects.requireNonNull(canal, "O canal do lote é obrigatório.");
		if (notificacoes == null || notificacoes.isEmpty()) {
			throw new IllegalArgumentException("O lote deve possuir ao menos uma notificação.");
		}
		notificacoes = List.copyOf(notificacoes);
		for (Notificacao notificacao : notificacoes) {
			if (!Objects.equals(
					usuarioDestinatario.getId(),
					notificacao.getUsuarioDestinatario().getId())
					|| canal != notificacao.getCanal()) {
				throw new IllegalArgumentException(
						"Todas as notificações do lote devem possuir destinatário e canal iguais.");
			}
		}
		if (notificacoes.size() > 1
				&& notificacoes.stream().anyMatch(notificacao -> !notificacao.getEvento().isAgrupavel())) {
			throw new IllegalArgumentException("Eventos individuais não podem compartilhar um lote.");
		}
	}

	public List<Long> idsNotificacoes() {
		return notificacoes.stream().map(Notificacao::getId).toList();
	}

	public boolean isAgrupavel() {
		return notificacoes.getFirst().getEvento().isAgrupavel();
	}
}
