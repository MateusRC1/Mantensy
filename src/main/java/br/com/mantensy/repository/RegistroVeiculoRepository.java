package br.com.mantensy.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;

public interface RegistroVeiculoRepository extends JpaRepository<RegistroVeiculo, Long> {

	boolean existsByVeiculoIdAndStatusAndProprietarioNoEnvioId(
			Long veiculoId,
			StatusRegistroVeiculo status,
			Long proprietarioNoEnvioId);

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

	List<RegistroVeiculo> findTop6ByVeiculoIdAndStatusAndTipoInOrderByDataDescIdDesc(
			Long veiculoId,
			StatusRegistroVeiculo status,
			Collection<TipoRegistro> tipos);

	@Query("""
			select r.tipo as tipo,
				year(r.data) as ano,
				month(r.data) as mes,
				count(r.id) as quantidade,
				coalesce(sum(r.valorTotal), 0.0) as valorTotal
			from RegistroVeiculo r
			where r.veiculo.id in :veiculoIds
				and r.status = :status
				and r.data >= :inicio
				and r.data <= :fim
			group by r.tipo, year(r.data), month(r.data)
			""")
	List<RegistroIndicadorAgregado> buscarIndicadoresAgregados(
			@Param("veiculoIds") List<Long> veiculoIds,
			@Param("status") StatusRegistroVeiculo status,
			@Param("inicio") LocalDateTime inicio,
			@Param("fim") LocalDateTime fim);
}
