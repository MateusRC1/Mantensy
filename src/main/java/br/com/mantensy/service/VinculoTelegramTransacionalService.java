package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.TokenUsuarioCandidato;
import br.com.mantensy.repository.TokenUsuarioRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.service.IntegracaoTelegramService.ResultadoVinculo;

@Service
public class VinculoTelegramTransacionalService {

	private final UsuarioRepository usuarioRepository;
	private final TokenUsuarioRepository tokenRepository;
	private final NotificacaoRepository notificacaoRepository;
	private final Clock clock;

	public VinculoTelegramTransacionalService(
			UsuarioRepository usuarioRepository,
			TokenUsuarioRepository tokenRepository,
			NotificacaoRepository notificacaoRepository,
			Clock clock) {
		this.usuarioRepository = usuarioRepository;
		this.tokenRepository = tokenRepository;
		this.notificacaoRepository = notificacaoRepository;
		this.clock = clock;
	}

	@Transactional
	public ResultadoVinculo vincular(
			TokenUsuarioCandidato candidato,
			String tokenHash,
			String chatId) {
		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(candidato.getUsuarioId())
				.orElse(null);
		TokenUsuario token = tokenRepository.findByIdParaAtualizacao(candidato.getId())
				.orElse(null);
		LocalDateTime agora = LocalDateTime.now(clock);

		if (token == null
				|| !tokenHash.equals(token.getTokenHash())
				|| !candidato.getUsuarioId().equals(token.getUsuario().getId())
				|| token.getFinalidade() != FinalidadeTokenUsuario.VINCULO_TELEGRAM
				|| token.getEmailDestino() != null
				|| token.getDataUtilizacao() != null
				|| token.getDataRevogacao() != null
				|| !agora.isBefore(token.getDataExpiracao())) {
			return ResultadoVinculo.TOKEN_INVALIDO;
		}

		if (usuario == null
				|| !Boolean.TRUE.equals(usuario.getAtivo())
				|| usuario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			return ResultadoVinculo.USUARIO_INVALIDO;
		}

		Optional<Usuario> usuarioDoChat = usuarioRepository.findByTelegramChatId(chatId);
		if (usuarioDoChat.isPresent() && !usuarioDoChat.get().getId().equals(usuario.getId())) {
			return ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO;
		}

		if (usuario.getTelegramChatId() != null
				&& !chatId.equals(usuario.getTelegramChatId())) {
			cancelarPendentes(usuario.getId());
		}
		usuario.setTelegramChatId(chatId);
		usuario.setTelegramDataVinculo(agora);
		usuario.setTelegramDataDesvinculo(null);
		token.setDataUtilizacao(agora);
		usuarioRepository.saveAndFlush(usuario);
		return ResultadoVinculo.SUCESSO;
	}

	private void cancelarPendentes(Long usuarioId) {
		notificacaoRepository.cancelarPendentesDoUsuarioECanal(
				usuarioId,
				CanalNotificacao.TELEGRAM,
				StatusNotificacao.PENDENTE,
				StatusNotificacao.CANCELADA);
	}
}
