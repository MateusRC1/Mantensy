package br.com.mantensy.service;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;

public interface ProcessadorNotificacao {

	boolean suporta(CanalNotificacao canal);

	void processar(Notificacao notificacao);
}
