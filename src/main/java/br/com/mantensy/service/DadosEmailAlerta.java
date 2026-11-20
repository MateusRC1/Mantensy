package br.com.mantensy.service;

import java.time.LocalDate;

import br.com.mantensy.enums.MotivoAlerta;

public record DadosEmailAlerta(
		String emailDestinatario,
		String nomeDestinatario,
		String marca,
		String modelo,
		String placa,
		String nomeItem,
		MotivoAlerta motivo,
		Integer quilometragemLimite,
		Integer quilometragemAtual,
		LocalDate dataLimite) {
}
