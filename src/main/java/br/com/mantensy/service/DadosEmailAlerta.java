package br.com.mantensy.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;

public record DadosEmailAlerta(
		Long notificacaoId,
		LocalDateTime dataCriacao,
		EventoNotificacao evento,
		Long veiculoId,
		String marca,
		String modelo,
		String placa,
		String nomeItem,
		MotivoAlerta motivo,
		Integer quilometragemLimite,
		Integer quilometragemAtual,
		LocalDate dataLimite) {
}
