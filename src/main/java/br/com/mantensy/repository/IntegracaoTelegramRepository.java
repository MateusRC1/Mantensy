package br.com.mantensy.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.IntegracaoTelegram;
import jakarta.persistence.LockModeType;

public interface IntegracaoTelegramRepository extends JpaRepository<IntegracaoTelegram, Long> {

	Optional<IntegracaoTelegram> findByUsuarioIdAndAtivoTrue(Long usuarioId);

	Optional<IntegracaoTelegram> findByChatIdAndAtivoTrue(String chatId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from IntegracaoTelegram i where i.usuario.id = :usuarioId")
	Optional<IntegracaoTelegram> findByUsuarioIdParaAtualizacao(@Param("usuarioId") Long usuarioId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from IntegracaoTelegram i where i.chatId = :chatId and i.ativo = true")
	Optional<IntegracaoTelegram> findAtivaByChatIdParaAtualizacao(@Param("chatId") String chatId);
}
