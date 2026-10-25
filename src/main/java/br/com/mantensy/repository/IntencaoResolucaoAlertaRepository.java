package br.com.mantensy.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.IntencaoResolucaoAlerta;

public interface IntencaoResolucaoAlertaRepository extends JpaRepository<IntencaoResolucaoAlerta, Long> {

	List<IntencaoResolucaoAlerta> findByItemRegistroRegistroId(Long registroId);

	void deleteByItemRegistroRegistroId(Long registroId);
}
