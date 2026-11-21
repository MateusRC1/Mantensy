package br.com.mantensy.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.TokenVinculoTelegram;
import jakarta.persistence.LockModeType;

public interface TokenVinculoTelegramRepository extends JpaRepository<TokenVinculoTelegram, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from TokenVinculoTelegram t join fetch t.usuario where t.tokenHash = :tokenHash")
	Optional<TokenVinculoTelegram> findByTokenHashParaAtualizacao(@Param("tokenHash") String tokenHash);

	@Modifying
	@Query("""
			update TokenVinculoTelegram t
			set t.dataRevogacao = :agora
			where t.usuario.id = :usuarioId
			  and t.dataUtilizacao is null
			  and t.dataRevogacao is null
			  and t.dataExpiracao > :agora
			""")
	int revogarValidosDoUsuario(@Param("usuarioId") Long usuarioId, @Param("agora") LocalDateTime agora);
}
