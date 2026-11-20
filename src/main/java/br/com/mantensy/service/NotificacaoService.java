package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;

@Service
public class NotificacaoService {

	private static final int VERSAO_CONFIRMACAO_INICIAL = 1;

	private final NotificacaoRepository notificacaoRepository;
	private final Clock clock;

	public NotificacaoService(NotificacaoRepository notificacaoRepository, Clock clock) {
		this.notificacaoRepository = notificacaoRepository;
		this.clock = clock;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Notificacao registrarConfirmacaoCadastro(Usuario usuario) {
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(EventoNotificacao.CONFIRMACAO_CADASTRO);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setStatus(StatusNotificacao.PENDENTE);
		notificacao.setDataCriacao(LocalDateTime.now(clock));
		notificacao.setTentativas(0);
		notificacao.setChaveIdempotencia(criarChaveConfirmacaoCadastro(usuario.getId()));
		return notificacaoRepository.save(notificacao);
	}

	private String criarChaveConfirmacaoCadastro(Long usuarioId) {
		return EventoNotificacao.CONFIRMACAO_CADASTRO.name()
				+ ":" + usuarioId
				+ ":" + CanalNotificacao.EMAIL.name()
				+ ":" + VERSAO_CONFIRMACAO_INICIAL;
	}
}
