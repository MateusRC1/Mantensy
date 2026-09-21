package br.com.autocare.autocare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.PropriedadeVeiculo;

public interface PropriedadeVeiculoRepository extends JpaRepository<PropriedadeVeiculo, Long> {

	Optional<PropriedadeVeiculo> findByVeiculoIdAndDataFimIsNull(Long veiculoId);

	List<PropriedadeVeiculo> findByUsuarioIdAndDataFimIsNull(Long usuarioId);
}
