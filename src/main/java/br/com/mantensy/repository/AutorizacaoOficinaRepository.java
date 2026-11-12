package br.com.mantensy.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.AutorizacaoOficina;
import jakarta.persistence.LockModeType;

public interface AutorizacaoOficinaRepository
		extends JpaRepository<AutorizacaoOficina, Long>, AutorizacaoOficinaRepositoryCustom {

	@Query("""
			select a.id as id, a.veiculo.id as veiculoId
			from AutorizacaoOficina a
			where a.codigoIdentificador = :codigoIdentificador
			""")
	Optional<AutorizacaoOficinaCandidata> findCandidataByCodigoIdentificador(
			@Param("codigoIdentificador") String codigoIdentificador);

	Optional<AutorizacaoOficina> findByCodigoIdentificador(String codigoIdentificador);

	boolean existsByCodigoIdentificador(String codigoIdentificador);

	@Query("""
			select a.id as id, a.veiculo.id as veiculoId, a.codigoHash as codigoHash
			from AutorizacaoOficina a
			where a.codigoIdentificador is null
			""")
	List<AutorizacaoOficinaCandidata> findCandidatasLegadas();

	List<AutorizacaoOficina> findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNullAndDataExpiracaoAfter(
			Long veiculoId,
			LocalDateTime agora);

	List<AutorizacaoOficina> findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(Long veiculoId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from AutorizacaoOficina a where a.id = :id")
	Optional<AutorizacaoOficina> findByIdParaAtualizacao(@Param("id") Long id);
}
