package br.com.mantensy.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.TokenConfirmacaoEmail;
import br.com.mantensy.enums.FinalidadeTokenConfirmacaoEmail;
import jakarta.persistence.LockModeType;

public interface TokenConfirmacaoEmailRepository extends JpaRepository<TokenConfirmacaoEmail, Long> {

	@Query("""
			select t.id as id, t.usuario.id as usuarioId
			from TokenConfirmacaoEmail t
			where t.tokenHash = :tokenHash
			""")
	Optional<TokenConfirmacaoEmailCandidato> findCandidatoByTokenHash(@Param("tokenHash") String tokenHash);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from TokenConfirmacaoEmail t where t.id = :id")
	Optional<TokenConfirmacaoEmail> findByIdParaAtualizacao(@Param("id") Long id);

	List<TokenConfirmacaoEmail> findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
			Long usuarioId,
			FinalidadeTokenConfirmacaoEmail finalidade);
}
