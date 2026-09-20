package br.com.autocare.autocare.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.autocare.autocare.entity.Empresa;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

	boolean existsByCnpj(String cnpj);

	boolean existsByUsuarioId(Long usuarioId);

	Optional<Empresa> findByUsuarioId(Long usuarioId);
}
