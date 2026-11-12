package br.com.mantensy.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.Veiculo;
import jakarta.persistence.LockModeType;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long> {

	boolean existsByPlaca(String placa);

	boolean existsByPlacaAndIdNot(String placa, Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select v from Veiculo v where v.id = :id")
	Optional<Veiculo> findByIdParaAtualizacao(@Param("id") Long id);
}
