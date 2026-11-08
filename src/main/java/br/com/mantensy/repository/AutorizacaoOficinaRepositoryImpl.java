package br.com.mantensy.repository;

import java.time.LocalDateTime;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

public class AutorizacaoOficinaRepositoryImpl implements AutorizacaoOficinaRepositoryCustom {

	@PersistenceContext
	private EntityManager entityManager;

	@Override
	public boolean inserirSeIdentificadorDisponivel(
			Long veiculoId,
			Long proprietarioGeradorId,
			String codigoHash,
			String codigoIdentificador,
			LocalDateTime dataCriacao,
			LocalDateTime dataExpiracao) {
		int linhasInseridas = entityManager.createNativeQuery("""
				insert into autorizacao_oficina (
					veiculo_id,
					proprietario_gerador_id,
					codigo_hash,
					codigo_identificador,
					data_criacao,
					data_expiracao
				) values (
					:veiculoId,
					:proprietarioGeradorId,
					:codigoHash,
					:codigoIdentificador,
					:dataCriacao,
					:dataExpiracao
				)
				on conflict (codigo_identificador) do nothing
				""")
				.setParameter("veiculoId", veiculoId)
				.setParameter("proprietarioGeradorId", proprietarioGeradorId)
				.setParameter("codigoHash", codigoHash)
				.setParameter("codigoIdentificador", codigoIdentificador)
				.setParameter("dataCriacao", dataCriacao)
				.setParameter("dataExpiracao", dataExpiracao)
				.executeUpdate();

		return linhasInseridas == 1;
	}
}
