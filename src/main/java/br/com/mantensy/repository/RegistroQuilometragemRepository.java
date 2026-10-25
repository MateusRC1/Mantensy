package br.com.mantensy.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.RegistroQuilometragem;

public interface RegistroQuilometragemRepository extends JpaRepository<RegistroQuilometragem, Long> {

	List<RegistroQuilometragem> findByVeiculoIdOrderByDataRegistroDesc(Long veiculoId);
}
