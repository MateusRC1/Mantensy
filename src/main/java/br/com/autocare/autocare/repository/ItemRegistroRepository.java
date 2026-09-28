package br.com.autocare.autocare.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.ItemRegistro;

public interface ItemRegistroRepository extends JpaRepository<ItemRegistro, Long> {

	List<ItemRegistro> findByRegistroId(Long registroId);

	List<ItemRegistro> findByRegistroVeiculoId(Long veiculoId);
}
