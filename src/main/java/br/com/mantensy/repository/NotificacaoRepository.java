package br.com.mantensy.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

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

	@Query("""
			select n
			from Notificacao n
			join fetch n.usuarioDestinatario
			where n.status = :status
			  and (n.dataProximaTentativa is null or n.dataProximaTentativa <= :agora)
			  and (n.evento not in :eventosAgrupaveis or n.dataCriacao <= :limiteAgrupamento)
			order by n.dataCriacao asc, n.id asc
			""")
	List<Notificacao> findPrimeiraElegivelParaProcessamento(
			@Param("status") StatusNotificacao status,
			@Param("agora") LocalDateTime agora,
			@Param("limiteAgrupamento") LocalDateTime limiteAgrupamento,
			@Param("eventosAgrupaveis") Collection<EventoNotificacao> eventosAgrupaveis,
			Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
	@Query("""
			select n
			from Notificacao n
			join fetch n.usuarioDestinatario
			where n.status = :status
			  and (n.dataProximaTentativa is null or n.dataProximaTentativa <= :agora)
			  and (n.evento not in :eventosAgrupaveis or n.dataCriacao <= :limiteAgrupamento)
			  and n.usuarioDestinatario.id = :usuarioId
			order by n.dataCriacao asc, n.id asc
			""")
	List<Notificacao> findPrimeiraElegivelDoUsuarioParaProcessamento(
			@Param("status") StatusNotificacao status,
			@Param("agora") LocalDateTime agora,
			@Param("limiteAgrupamento") LocalDateTime limiteAgrupamento,
			@Param("eventosAgrupaveis") Collection<EventoNotificacao> eventosAgrupaveis,
			@Param("usuarioId") Long usuarioId,
			Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
	@Query("""
			select n
			from Notificacao n
			join fetch n.usuarioDestinatario
			where n.status = :status
			  and (n.dataProximaTentativa is null or n.dataProximaTentativa <= :agora)
			  and n.dataCriacao <= :limiteAgrupamento
			  and n.evento in :eventosAgrupaveis
			  and n.usuarioDestinatario.id = :usuarioId
			  and n.canal = :canal
			  and n.id <> :notificacaoInicialId
			order by n.dataCriacao asc, n.id asc
			""")
	List<Notificacao> findAgrupaveisDoGrupoParaProcessamento(
			@Param("status") StatusNotificacao status,
			@Param("agora") LocalDateTime agora,
			@Param("limiteAgrupamento") LocalDateTime limiteAgrupamento,
			@Param("eventosAgrupaveis") Collection<EventoNotificacao> eventosAgrupaveis,
			@Param("usuarioId") Long usuarioId,
			@Param("canal") CanalNotificacao canal,
			@Param("notificacaoInicialId") Long notificacaoInicialId,
			Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select n from Notificacao n where n.id = :id")
	Optional<Notificacao> findByIdParaAtualizacao(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select n from Notificacao n where n.id in :ids order by n.id")
	List<Notificacao> findTodasPorIdParaAtualizacao(@Param("ids") Collection<Long> ids);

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

	@Modifying
	@Query("""
			update Notificacao n
			set n.status = :cancelada,
			    n.dataProximaTentativa = null,
			    n.ultimoErro = null
			where n.usuarioDestinatario.id = :usuarioId
			  and n.canal = :canal
			  and n.status = :pendente
			""")
	int cancelarPendentesDoUsuarioECanal(
			@Param("usuarioId") Long usuarioId,
			@Param("canal") CanalNotificacao canal,
			@Param("pendente") StatusNotificacao pendente,
			@Param("cancelada") StatusNotificacao cancelada);
}
