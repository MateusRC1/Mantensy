package br.com.autocare.autocare.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.Veiculo;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long> {

	boolean existsByPlaca(String placa);
}
