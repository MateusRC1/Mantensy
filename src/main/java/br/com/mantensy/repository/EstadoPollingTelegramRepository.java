package br.com.mantensy.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.EstadoPollingTelegram;
import jakarta.persistence.LockModeType;

public interface EstadoPollingTelegramRepository extends JpaRepository<EstadoPollingTelegram, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select e from EstadoPollingTelegram e where e.id = :id")
	Optional<EstadoPollingTelegram> findByIdParaAtualizacao(@Param("id") Long id);
}
