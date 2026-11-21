package br.com.mantensy.service;

import br.com.mantensy.enums.CanalNotificacao;

public interface ProcessadorNotificacao {

	boolean suporta(CanalNotificacao canal);

	void processar(LoteNotificacao lote);
}
