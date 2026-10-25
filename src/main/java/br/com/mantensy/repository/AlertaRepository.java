package br.com.mantensy.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.enums.StatusAlerta;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

	Optional<Alerta> findByItemOrigemIdAndStatus(Long itemOrigemId, StatusAlerta status);

	boolean existsByItemOrigemIdAndStatus(Long itemOrigemId, StatusAlerta status);

	List<Alerta> findByItemOrigemRegistroVeiculoIdAndStatusOrderByDataGeracaoDesc(
			Long veiculoId,
			StatusAlerta status);
}
