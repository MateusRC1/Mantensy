package br.com.mantensy.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import jakarta.persistence.LockModeType;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

	boolean existsByChaveIdempotencia(String chaveIdempotencia);

	List<Notificacao> findByUsuarioDestinatarioId(Long usuarioId);

	Optional<Notificacao> findFirstByUsuarioDestinatarioIdAndEventoAndCanalOrderByDataCriacaoDescIdDesc(
			Long usuarioId,
			EventoNotificacao evento,
			CanalNotificacao canal);

	long countByUsuarioDestinatarioIdAndEventoAndCanal(
			Long usuarioId,
			EventoNotificacao evento,
			CanalNotificacao canal);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select n
			from Notificacao n
			join fetch n.usuarioDestinatario
			where n.status = :status
			  and (n.dataProximaTentativa is null or n.dataProximaTentativa <= :agora)
			order by n.dataCriacao asc, n.id asc
			""")
	List<Notificacao> findProntasParaProcessamento(
			@Param("status") StatusNotificacao status,
			@Param("agora") LocalDateTime agora,
			Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select n from Notificacao n where n.id = :id")
	Optional<Notificacao> findByIdParaAtualizacao(@Param("id") Long id);

	@Modifying
	@Query("""
			update Notificacao n
			set n.status = :pendente,
			    n.dataProximaTentativa = :agora,
			    n.ultimoErro = :erro
			where n.status = :processando
			  and n.dataProcessamento < :limite
			""")
	int recuperarProcessamentosInterrompidos(
			@Param("processando") StatusNotificacao processando,
			@Param("pendente") StatusNotificacao pendente,
			@Param("limite") LocalDateTime limite,
			@Param("agora") LocalDateTime agora,
			@Param("erro") String erro);
}
