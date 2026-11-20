package br.com.mantensy.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

@Component
@ConditionalOnProperty(
		prefix = "mantensy.mail",
		name = "enabled",
		havingValue = "false",
		matchIfMissing = true)
public class ProcessadorEmailDesabilitado implements ProcessadorNotificacao {

	@Override
	public boolean suporta(CanalNotificacao canal) {
		return canal == CanalNotificacao.EMAIL;
	}

	@Override
	public void processar(Notificacao notificacao) {
		throw new FalhaPermanenteNotificacaoException("O envio de e-mail está desabilitado.");
	}
}
