package br.com.mantensy.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoAlerta;

public interface ItemRegistroRepository extends JpaRepository<ItemRegistro, Long> {

	List<ItemRegistro> findByRegistroId(Long registroId);

	List<ItemRegistro> findByRegistroIdInOrderByRegistroIdAscIdAsc(List<Long> registroIds);

	List<ItemRegistro> findByRegistroVeiculoIdAndRegistroStatus(
			Long veiculoId,
			StatusRegistroVeiculo status);

	@Query("""
			select i.id as itemId, v.id as veiculoId
			from ItemRegistro i
			join i.registro r
			join r.veiculo v
			where i.id > :aposId
			  and r.status = :statusRegistro
			  and i.dataLimite is not null
			  and i.dataLimite <= :dataMaxima
			  and not exists (
			      select a.id from Alerta a
			      where a.itemOrigem = i and a.status = :statusResolvido
			  )
			  and not exists (
			      select a.id from Alerta a
			      where a.itemOrigem = i
			        and a.status = :statusAtivo
			        and a.tipo = :tipoVencido
			  )
			order by i.id
			""")
	List<CandidatoProcessamentoTemporal> findCandidatosProcessamentoTemporal(
			@Param("aposId") Long aposId,
			@Param("dataMaxima") LocalDate dataMaxima,
			@Param("statusRegistro") StatusRegistroVeiculo statusRegistro,
			@Param("statusResolvido") StatusAlerta statusResolvido,
			@Param("statusAtivo") StatusAlerta statusAtivo,
			@Param("tipoVencido") TipoAlerta tipoVencido,
			Pageable pageable);

	@Query("""
			select i
			from ItemRegistro i
			join fetch i.registro r
			join fetch r.veiculo
			where i.id in :ids
			""")
	List<ItemRegistro> findByIdInComRegistroEVeiculo(@Param("ids") List<Long> ids);

	interface CandidatoProcessamentoTemporal {

		Long getItemId();

		Long getVeiculoId();
	}
}
