package br.com.autocare.autocare.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.TransferenciaVeiculo;
import br.com.autocare.autocare.enums.StatusTransferencia;

public interface TransferenciaVeiculoRepository extends JpaRepository<TransferenciaVeiculo, Long> {

	boolean existsByVeiculoIdAndStatus(Long veiculoId, StatusTransferencia status);

	List<TransferenciaVeiculo> findByDestinatarioIdAndStatusOrderByDataSolicitacaoDesc(
			Long destinatarioId,
			StatusTransferencia status);
}
