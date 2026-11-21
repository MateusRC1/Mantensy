package br.com.mantensy.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import jakarta.persistence.LockModeType;

public interface TokenUsuarioRepository extends JpaRepository<TokenUsuario, Long> {

	@Query("""
			select t.id as id, t.usuario.id as usuarioId
			from TokenUsuario t
			where t.tokenHash = :tokenHash
			""")
	Optional<TokenUsuarioCandidato> findCandidatoByTokenHash(@Param("tokenHash") String tokenHash);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from TokenUsuario t where t.id = :id")
	Optional<TokenUsuario> findByIdParaAtualizacao(@Param("id") Long id);

	List<TokenUsuario> findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
			Long usuarioId,
			FinalidadeTokenUsuario finalidade);
}
