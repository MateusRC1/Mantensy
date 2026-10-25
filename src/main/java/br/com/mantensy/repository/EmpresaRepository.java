package br.com.mantensy.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.mantensy.entity.Empresa;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

	boolean existsByCnpj(String cnpj);

	boolean existsByUsuarioId(Long usuarioId);

	Optional<Empresa> findByUsuarioId(Long usuarioId);
}
