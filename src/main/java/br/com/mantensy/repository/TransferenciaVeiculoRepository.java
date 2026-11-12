package br.com.mantensy.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.TransferenciaVeiculo;
import br.com.mantensy.enums.StatusTransferencia;

public interface TransferenciaVeiculoRepository extends JpaRepository<TransferenciaVeiculo, Long> {

	boolean existsByVeiculoIdAndStatus(Long veiculoId, StatusTransferencia status);

	@Query("select t.veiculo.id from TransferenciaVeiculo t where t.id = :id")
	Optional<Long> findVeiculoIdById(@Param("id") Long id);

	@EntityGraph(attributePaths = {"veiculo", "solicitante", "destinatario"})
	List<TransferenciaVeiculo> findByDestinatarioIdAndStatusOrderByDataSolicitacaoDesc(
			Long destinatarioId,
			StatusTransferencia status);

	@EntityGraph(attributePaths = {"veiculo", "solicitante", "destinatario"})
	List<TransferenciaVeiculo> findBySolicitanteIdAndStatusOrderByDataSolicitacaoDesc(
			Long solicitanteId,
			StatusTransferencia status);

	@EntityGraph(attributePaths = {"veiculo", "solicitante", "destinatario"})
	List<TransferenciaVeiculo> findBySolicitanteIdOrderByDataSolicitacaoDesc(Long solicitanteId);
}
