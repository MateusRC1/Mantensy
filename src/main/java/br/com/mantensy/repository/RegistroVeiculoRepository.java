package br.com.mantensy.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;

public interface RegistroVeiculoRepository extends JpaRepository<RegistroVeiculo, Long> {

	@Query("select r.veiculo.id from RegistroVeiculo r where r.id = :id")
	Optional<Long> findVeiculoIdById(@Param("id") Long id);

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
