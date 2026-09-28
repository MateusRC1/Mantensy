package br.com.autocare.autocare.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.RegistroQuilometragem;

public interface RegistroQuilometragemRepository extends JpaRepository<RegistroQuilometragem, Long> {

	List<RegistroQuilometragem> findByVeiculoIdOrderByDataRegistroDesc(Long veiculoId);
}
