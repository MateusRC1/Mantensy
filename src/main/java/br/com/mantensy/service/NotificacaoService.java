package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.IntegracaoTelegramRepository;
import br.com.mantensy.enums.TipoUsuario;

@Service
public class NotificacaoService {

	private final NotificacaoRepository notificacaoRepository;
	private final IntegracaoTelegramRepository integracaoTelegramRepository;
	private final Clock clock;

	public NotificacaoService(
			NotificacaoRepository notificacaoRepository,
			IntegracaoTelegramRepository integracaoTelegramRepository,
			Clock clock) {
		this.notificacaoRepository = notificacaoRepository;
		this.integracaoTelegramRepository = integracaoTelegramRepository;
		this.clock = clock;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Notificacao registrarConfirmacaoCadastro(Usuario usuario) {
		return registrar(
				usuario,
				EventoNotificacao.CONFIRMACAO_CADASTRO,
				CanalNotificacao.EMAIL,
				usuario.getEmail());
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Notificacao registrarReenvioConfirmacaoCadastro(Usuario usuario) {
		return registrar(
				usuario,
				EventoNotificacao.CONFIRMACAO_CADASTRO,
				CanalNotificacao.EMAIL,
				usuario.getEmail());
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Notificacao registrarConfirmacaoAlteracaoEmail(Usuario usuario, String emailDestino) {
		return registrar(
				usuario,
				EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL,
				CanalNotificacao.EMAIL,
				emailDestino);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Notificacao registrarAlerta(
			Usuario usuario,
			Alerta alerta,
			EventoNotificacao evento) {
		if (evento != EventoNotificacao.ALERTA_PROXIMO
				&& evento != EventoNotificacao.ALERTA_VENCIDO) {
			throw new IllegalArgumentException("Evento informado não pertence a um alerta.");
		}
		if (alerta.getId() == null) {
			throw new IllegalStateException("O alerta deve estar persistido antes da notificação.");
		}

		Notificacao notificacaoEmail = criarNotificacao(
				usuario,
				evento,
				CanalNotificacao.EMAIL,
				null);
		notificacaoEmail.setAlerta(alerta);
		notificacaoEmail.setChaveIdempotencia(
				"ALERTA:" + alerta.getId() + ":" + evento.name() + ":EMAIL");
		notificacaoRepository.save(notificacaoEmail);

		if (Boolean.TRUE.equals(usuario.getAtivo())
				&& usuario.getTipoUsuario() == TipoUsuario.PROPRIETARIO) {
			integracaoTelegramRepository.findByUsuarioIdAndAtivoTrue(usuario.getId())
					.ifPresent(integracao -> {
						Notificacao notificacaoTelegram = criarNotificacao(
								usuario,
								evento,
								CanalNotificacao.TELEGRAM,
								integracao.getChatId());
						notificacaoTelegram.setAlerta(alerta);
						notificacaoTelegram.setChaveIdempotencia(
								"ALERTA:" + alerta.getId() + ":" + evento.name() + ":TELEGRAM");
						notificacaoRepository.save(notificacaoTelegram);
					});
		}
		return notificacaoEmail;
	}

	private Notificacao registrar(
			Usuario usuario,
			EventoNotificacao evento,
			CanalNotificacao canal,
			String destino) {
		long versao = notificacaoRepository.countByUsuarioDestinatarioIdAndEventoAndCanal(
				usuario.getId(),
				evento,
				canal) + 1;
		Notificacao notificacao = criarNotificacao(usuario, evento, canal, destino);
		notificacao.setChaveIdempotencia(criarChave(evento, usuario.getId(), canal, versao));
		return notificacaoRepository.save(notificacao);
	}

	private Notificacao criarNotificacao(
			Usuario usuario,
			EventoNotificacao evento,
			CanalNotificacao canal,
			String destino) {
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(evento);
		notificacao.setCanal(canal);
		notificacao.setStatus(StatusNotificacao.PENDENTE);
		notificacao.setDataCriacao(LocalDateTime.now(clock));
		notificacao.setTentativas(0);
		notificacao.setDestino(destino);
		return notificacao;
	}

	private String criarChave(
			EventoNotificacao evento,
			Long usuarioId,
			CanalNotificacao canal,
			long versao) {
		return evento.name()
				+ ":" + usuarioId
				+ ":" + canal.name()
				+ ":" + versao;
	}
}
