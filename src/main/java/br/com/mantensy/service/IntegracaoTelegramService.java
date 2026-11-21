package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.StatusIntegracaoTelegramResponse;
import br.com.mantensy.dto.VinculoTelegramResponse;
import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.IntegracaoTelegramIndisponivelException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.TokenUsuarioCandidato;
import br.com.mantensy.repository.TokenUsuarioRepository;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class IntegracaoTelegramService {

	private static final Pattern FORMATO_TOKEN = Pattern.compile("^[A-Za-z0-9_-]{43}$");
	private static final Pattern FORMATO_USERNAME = Pattern.compile("^[A-Za-z0-9_]{5,32}$");

	private final TokenUsuarioRepository tokenRepository;
	private final NotificacaoRepository notificacaoRepository;
	private final UsuarioRepository usuarioRepository;
	private final VinculoTelegramTransacionalService vinculoTransacionalService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final GeradorTokenVinculoTelegram geradorToken;
	private final Clock clock;
	private final boolean telegramHabilitado;
	private final String botUsername;
	private final long expiracaoMinutos;

	public IntegracaoTelegramService(
			TokenUsuarioRepository tokenRepository,
			NotificacaoRepository notificacaoRepository,
			UsuarioRepository usuarioRepository,
			VinculoTelegramTransacionalService vinculoTransacionalService,
			UsuarioAutenticadoService usuarioAutenticadoService,
			GeradorTokenVinculoTelegram geradorToken,
			Clock clock,
			@Value("${mantensy.telegram.enabled:false}") boolean telegramHabilitado,
			@Value("${mantensy.telegram.bot-username:}") String botUsername,
			@Value("${mantensy.telegram.link-expiration-minutes:10}") long expiracaoMinutos) {
		if (expiracaoMinutos <= 0) {
			throw new IllegalStateException("A validade do vínculo Telegram deve ser maior que zero.");
		}
		this.tokenRepository = tokenRepository;
		this.notificacaoRepository = notificacaoRepository;
		this.usuarioRepository = usuarioRepository;
		this.vinculoTransacionalService = vinculoTransacionalService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.geradorToken = geradorToken;
		this.clock = clock;
		this.telegramHabilitado = telegramHabilitado;
		this.botUsername = normalizarUsername(botUsername);
		this.expiracaoMinutos = expiracaoMinutos;
	}

	@Transactional
	public VinculoTelegramResponse gerarVinculo() {
		validarDisponibilidade();
		Usuario usuarioAutenticado = usuarioAutenticadoService.getUsuario();
		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(usuarioAutenticado.getId())
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioAutenticado.getId()));
		validarProprietarioAtivo(usuario);

		LocalDateTime agora = LocalDateTime.now(clock);
		revogarTokensPendentes(usuario.getId(), agora);
		GeradorTokenVinculoTelegram.TokenGerado tokenGerado = geradorToken.gerar();
		TokenUsuario token = new TokenUsuario();
		token.setUsuario(usuario);
		token.setTokenHash(tokenGerado.tokenHash());
		token.setFinalidade(FinalidadeTokenUsuario.VINCULO_TELEGRAM);
		token.setEmailDestino(null);
		token.setDataCriacao(agora);
		token.setDataExpiracao(agora.plusMinutes(expiracaoMinutos));
		tokenRepository.save(token);

		String url = "https://t.me/" + botUsername + "?start=" + tokenGerado.tokenPuro();
		return new VinculoTelegramResponse(url, token.getDataExpiracao());
	}

	@Transactional(readOnly = true)
	public StatusIntegracaoTelegramResponse consultarStatus() {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		validarProprietarioAtivo(usuario);
		return new StatusIntegracaoTelegramResponse(
				usuario.getTelegramChatId() != null,
				usuario.getTelegramChatId() == null ? null : usuario.getTelegramDataVinculo());
	}

	@Transactional
	public void desconectarUsuarioAutenticado() {
		Usuario usuarioAutenticado = usuarioAutenticadoService.getUsuario();
		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(usuarioAutenticado.getId())
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioAutenticado.getId()));
		validarProprietarioAtivo(usuario);
		desativar(usuario);
	}

	public ResultadoVinculo vincular(String tokenPuro, String chatId, String tipoChat) {
		if (tokenPuro == null || !FORMATO_TOKEN.matcher(tokenPuro).matches()) {
			return ResultadoVinculo.TOKEN_INVALIDO;
		}
		if (!"private".equals(tipoChat)) {
			return ResultadoVinculo.CHAT_NAO_PRIVADO;
		}

		String tokenHash = geradorToken.calcularHash(tokenPuro);
		Optional<TokenUsuarioCandidato> candidato = tokenRepository.findCandidatoByTokenHash(tokenHash);
		if (candidato.isEmpty()) {
			return ResultadoVinculo.TOKEN_INVALIDO;
		}

		try {
			return vinculoTransacionalService.vincular(candidato.get(), tokenHash, chatId);
		}
		catch (DataIntegrityViolationException exception) {
			return ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO;
		}
	}

	@Transactional(readOnly = true)
	public boolean estaVinculado(String chatId) {
		return usuarioRepository.findByTelegramChatId(chatId).isPresent();
	}

	@Transactional
	public boolean desconectarPorChat(String chatId) {
		Optional<Usuario> usuario = usuarioRepository.findByTelegramChatIdParaAtualizacao(chatId);
		if (usuario.isEmpty()) {
			return false;
		}
		desativar(usuario.get());
		return true;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void desativarDestinoInvalido(Long usuarioId, String chatId) {
		usuarioRepository.findByIdParaAtualizacao(usuarioId)
				.filter(usuario -> chatId.equals(usuario.getTelegramChatId()))
				.ifPresent(this::desativar);
	}

	@Transactional(readOnly = true)
	public Optional<Usuario> buscarAtivaDoUsuario(Long usuarioId) {
		return usuarioRepository.findById(usuarioId)
				.filter(usuario -> usuario.getTelegramChatId() != null);
	}

	private void desativar(Usuario usuario) {
		if (usuario.getTelegramChatId() == null) {
			return;
		}
		cancelarPendentes(usuario.getId());
		usuario.setTelegramChatId(null);
		usuario.setTelegramDataDesvinculo(LocalDateTime.now(clock));
	}

	private void revogarTokensPendentes(Long usuarioId, LocalDateTime agora) {
		List<TokenUsuario> tokens = tokenRepository
				.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
						usuarioId,
						FinalidadeTokenUsuario.VINCULO_TELEGRAM);
		tokens.forEach(token -> token.setDataRevogacao(agora));
	}

	private void cancelarPendentes(Long usuarioId) {
		notificacaoRepository.cancelarPendentesDoUsuarioECanal(
				usuarioId,
				CanalNotificacao.TELEGRAM,
				StatusNotificacao.PENDENTE,
				StatusNotificacao.CANCELADA);
	}

	private void validarDisponibilidade() {
		if (!telegramHabilitado || !FORMATO_USERNAME.matcher(botUsername).matches()) {
			throw new IntegracaoTelegramIndisponivelException();
		}
	}

	private void validarProprietarioAtivo(Usuario usuario) {
		if (!Boolean.TRUE.equals(usuario.getAtivo()) || usuario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}
	}

	private String normalizarUsername(String username) {
		if (username == null) {
			return "";
		}
		String normalizado = username.trim();
		return normalizado.startsWith("@") ? normalizado.substring(1) : normalizado;
	}

	public enum ResultadoVinculo {
		SUCESSO,
		TOKEN_INVALIDO,
		CHAT_NAO_PRIVADO,
		CHAT_VINCULADO_A_OUTRO_USUARIO,
		USUARIO_INVALIDO
	}
}
