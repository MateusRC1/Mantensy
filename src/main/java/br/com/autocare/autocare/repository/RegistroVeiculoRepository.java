package br.com.autocare.autocare.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.RegistroVeiculo;
import br.com.autocare.autocare.enums.StatusRegistroVeiculo;

public interface RegistroVeiculoRepository extends JpaRepository<RegistroVeiculo, Long> {

	List<RegistroVeiculo> findByVeiculoIdAndStatusOrderByDataDesc(
			Long veiculoId,
			StatusRegistroVeiculo status);

	List<RegistroVeiculo> findByVeiculoIdInAndStatusOrderByDataDesc(
			List<Long> veiculoIds,
			StatusRegistroVeiculo status);

	List<RegistroVeiculo> findByEmpresaIdOrderByDataDesc(Long empresaId);

	List<RegistroVeiculo> findByEmpresaIdAndStatusOrderByDataDesc(
			Long empresaId,
			StatusRegistroVeiculo status);
}
