package br.com.autocare.autocare.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.IntencaoResolucaoAlerta;

public interface IntencaoResolucaoAlertaRepository extends JpaRepository<IntencaoResolucaoAlerta, Long> {

	List<IntencaoResolucaoAlerta> findByItemRegistroRegistroId(Long registroId);

	void deleteByItemRegistroRegistroId(Long registroId);
}
