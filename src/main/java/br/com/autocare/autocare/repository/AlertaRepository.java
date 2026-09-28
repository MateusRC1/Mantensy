package br.com.autocare.autocare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.Alerta;
import br.com.autocare.autocare.enums.StatusAlerta;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

	Optional<Alerta> findByItemOrigemIdAndStatus(Long itemOrigemId, StatusAlerta status);

	boolean existsByItemOrigemIdAndStatus(Long itemOrigemId, StatusAlerta status);

	List<Alerta> findByItemOrigemRegistroVeiculoIdAndStatusOrderByDataGeracaoDesc(
			Long veiculoId,
			StatusAlerta status);
}
