package br.com.mantensy.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.TransferenciaVeiculo;
import br.com.mantensy.enums.StatusTransferencia;

public interface TransferenciaVeiculoRepository extends JpaRepository<TransferenciaVeiculo, Long> {

	boolean existsByVeiculoIdAndStatus(Long veiculoId, StatusTransferencia status);

	List<TransferenciaVeiculo> findByDestinatarioIdAndStatusOrderByDataSolicitacaoDesc(
			Long destinatarioId,
			StatusTransferencia status);
}
