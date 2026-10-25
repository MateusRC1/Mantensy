package br.com.mantensy.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.Veiculo;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long> {

	boolean existsByPlaca(String placa);
}
