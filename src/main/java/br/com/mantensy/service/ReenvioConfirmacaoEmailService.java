package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class ReenvioConfirmacaoEmailService {

	private final UsuarioRepository usuarioRepository;
	private final NotificacaoRepository notificacaoRepository;
	private final NotificacaoService notificacaoService;
	private final Clock clock;
	private final long intervaloReenvioSegundos;

	public ReenvioConfirmacaoEmailService(
			UsuarioRepository usuarioRepository,
			NotificacaoRepository notificacaoRepository,
			NotificacaoService notificacaoService,
			Clock clock,
			@Value("${mantensy.confirmacao-email.intervalo-reenvio-segundos:60}")
			long intervaloReenvioSegundos) {
		if (intervaloReenvioSegundos <= 0) {
			throw new IllegalStateException("O intervalo de reenvio deve ser maior que zero.");
		}
		this.usuarioRepository = usuarioRepository;
		this.notificacaoRepository = notificacaoRepository;
		this.notificacaoService = notificacaoService;
		this.clock = clock;
		this.intervaloReenvioSegundos = intervaloReenvioSegundos;
	}

	@Transactional
	public void solicitar(String email) {
		String emailNormalizado = NormalizadorEmail.normalizar(email);
		Optional<Usuario> usuarioEncontrado = usuarioRepository.findByEmailParaAtualizacao(emailNormalizado);
		if (usuarioEncontrado.isEmpty()) {
			return;
		}

		Usuario usuario = usuarioEncontrado.get();
		if (!Boolean.TRUE.equals(usuario.getAtivo()) || !Boolean.FALSE.equals(usuario.getEmailVerificado())) {
			return;
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		Optional<Notificacao> ultimaNotificacao = notificacaoRepository
				.findFirstByUsuarioDestinatarioIdAndEventoAndCanalOrderByDataCriacaoDescIdDesc(
						usuario.getId(),
						EventoNotificacao.CONFIRMACAO_CADASTRO,
						CanalNotificacao.EMAIL);
		if (ultimaNotificacao.isPresent()
				&& ultimaNotificacao.get().getDataCriacao()
						.isAfter(agora.minusSeconds(intervaloReenvioSegundos))) {
			return;
		}

		notificacaoService.registrarReenvioConfirmacaoCadastro(usuario);
	}
}
