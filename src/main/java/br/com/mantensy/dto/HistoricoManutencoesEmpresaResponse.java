package br.com.mantensy.dto;

import java.util.List;

public record HistoricoManutencoesEmpresaResponse(
		List<RegistroHistoricoManutencaoEmpresaResponse> registros) {
}
