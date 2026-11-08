package br.com.mantensy.repository;

import java.time.LocalDateTime;

public interface AutorizacaoOficinaRepositoryCustom {

	boolean inserirSeIdentificadorDisponivel(
			Long veiculoId,
			Long proprietarioGeradorId,
			String codigoHash,
			String codigoIdentificador,
			LocalDateTime dataCriacao,
			LocalDateTime dataExpiracao);
}
