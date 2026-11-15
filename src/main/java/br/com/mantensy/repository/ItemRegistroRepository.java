package br.com.mantensy.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.enums.StatusRegistroVeiculo;

public interface ItemRegistroRepository extends JpaRepository<ItemRegistro, Long> {

	List<ItemRegistro> findByRegistroId(Long registroId);

	List<ItemRegistro> findByRegistroIdInOrderByRegistroIdAscIdAsc(List<Long> registroIds);

	List<ItemRegistro> findByRegistroVeiculoIdAndRegistroStatus(
			Long veiculoId,
			StatusRegistroVeiculo status);
}
