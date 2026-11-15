package br.com.mantensy.dto;

import java.time.LocalDateTime;
import java.util.List;

import br.com.mantensy.enums.TipoRegistro;

public record RegistroHistoricoManutencaoEmpresaResponse(
		LocalDateTime data,
		Integer quilometragem,
		TipoRegistro tipo,
		List<ItemHistoricoManutencaoEmpresaResponse> itens) {
}
