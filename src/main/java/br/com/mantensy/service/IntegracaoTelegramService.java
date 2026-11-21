package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.StatusIntegracaoTelegramResponse;
import br.com.mantensy.dto.VinculoTelegramResponse;
import br.com.mantensy.entity.IntegracaoTelegram;
import br.com.mantensy.entity.TokenVinculoTelegram;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.IntegracaoTelegramIndisponivelException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.repository.IntegracaoTelegramRepository;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.TokenVinculoTelegramRepository;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class IntegracaoTelegramService {

	private static final Pattern FORMATO_TOKEN = Pattern.compile("^[A-Za-z0-9_-]{43}$");
	private static final Pattern FORMATO_USERNAME = Pattern.compile("^[A-Za-z0-9_]{5,32}$");

	private final IntegracaoTelegramRepository integracaoRepository;
	private final TokenVinculoTelegramRepository tokenRepository;
	private final NotificacaoRepository notificacaoRepository;
	private final UsuarioRepository usuarioRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final GeradorTokenVinculoTelegram geradorToken;
	private final Clock clock;
	private final boolean telegramHabilitado;
	private final String botUsername;
	private final long expiracaoMinutos;

	public IntegracaoTelegramService(
			IntegracaoTelegramRepository integracaoRepository,
			TokenVinculoTelegramRepository tokenRepository,
			NotificacaoRepository notificacaoRepository,
			UsuarioRepository usuarioRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			GeradorTokenVinculoTelegram geradorToken,
			Clock clock,
			@Value("${mantensy.telegram.enabled:false}") boolean telegramHabilitado,
			@Value("${mantensy.telegram.bot-username:}") String botUsername,
			@Value("${mantensy.telegram.link-expiration-minutes:10}") long expiracaoMinutos) {
		if (expiracaoMinutos <= 0) {
			throw new IllegalStateException("A validade do vínculo Telegram deve ser maior que zero.");
		}
		this.integracaoRepository = integracaoRepository;
		this.tokenRepository = tokenRepository;
		this.notificacaoRepository = notificacaoRepository;
		this.usuarioRepository = usuarioRepository;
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
		tokenRepository.revogarValidosDoUsuario(usuario.getId(), agora);
		GeradorTokenVinculoTelegram.TokenGerado tokenGerado = geradorToken.gerar();
		TokenVinculoTelegram token = new TokenVinculoTelegram();
		token.setUsuario(usuario);
		token.setTokenHash(tokenGerado.tokenHash());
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
		return integracaoRepository.findByUsuarioIdAndAtivoTrue(usuario.getId())
				.map(integracao -> new StatusIntegracaoTelegramResponse(
						true,
						integracao.getDataVinculo()))
				.orElseGet(() -> new StatusIntegracaoTelegramResponse(false, null));
	}

	@Transactional
	public void desconectarUsuarioAutenticado() {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		validarProprietarioAtivo(usuario);
		desativarDoUsuario(usuario.getId());
	}

	@Transactional
	public ResultadoVinculo vincular(String tokenPuro, String chatId, String tipoChat) {
		if (tokenPuro == null || !FORMATO_TOKEN.matcher(tokenPuro).matches()) {
			return ResultadoVinculo.TOKEN_INVALIDO;
		}
		if (!"private".equals(tipoChat)) {
			return ResultadoVinculo.CHAT_NAO_PRIVADO;
		}

		String tokenHash = geradorToken.calcularHash(tokenPuro);
		Optional<TokenVinculoTelegram> tokenEncontrado = tokenRepository
				.findByTokenHashParaAtualizacao(tokenHash);
		if (tokenEncontrado.isEmpty()) {
			return ResultadoVinculo.TOKEN_INVALIDO;
		}

		TokenVinculoTelegram token = tokenEncontrado.get();
		LocalDateTime agora = LocalDateTime.now(clock);
		if (token.getDataUtilizacao() != null
				|| token.getDataRevogacao() != null
				|| !agora.isBefore(token.getDataExpiracao())) {
			return ResultadoVinculo.TOKEN_INVALIDO;
		}

		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(token.getUsuario().getId())
				.orElse(null);
		if (usuario == null || !Boolean.TRUE.equals(usuario.getAtivo())
				|| usuario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			return ResultadoVinculo.USUARIO_INVALIDO;
		}

		Optional<IntegracaoTelegram> integracaoDoChat = integracaoRepository
				.findAtivaByChatIdParaAtualizacao(chatId);
		if (integracaoDoChat.isPresent()
				&& !integracaoDoChat.get().getUsuario().getId().equals(usuario.getId())) {
			return ResultadoVinculo.CHAT_VINCULADO_A_OUTRO_USUARIO;
		}

		IntegracaoTelegram integracao = integracaoRepository
				.findByUsuarioIdParaAtualizacao(usuario.getId())
				.orElseGet(IntegracaoTelegram::new);
		if (integracao.getId() != null
				&& Boolean.TRUE.equals(integracao.getAtivo())
				&& !chatId.equals(integracao.getChatId())) {
			cancelarPendentes(usuario.getId());
		}
		integracao.setUsuario(usuario);
		integracao.setChatId(chatId);
		integracao.setAtivo(true);
		integracao.setDataVinculo(agora);
		integracao.setDataDesvinculo(null);
		integracaoRepository.save(integracao);
		token.setDataUtilizacao(agora);
		return ResultadoVinculo.SUCESSO;
	}

	@Transactional(readOnly = true)
	public boolean estaVinculado(String chatId) {
		return integracaoRepository.findByChatIdAndAtivoTrue(chatId).isPresent();
	}

	@Transactional
	public boolean desconectarPorChat(String chatId) {
		Optional<IntegracaoTelegram> integracao = integracaoRepository
				.findAtivaByChatIdParaAtualizacao(chatId);
		if (integracao.isEmpty()) {
			return false;
		}
		desativar(integracao.get());
		return true;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void desativarDestinoInvalido(Long usuarioId, String chatId) {
		integracaoRepository.findByUsuarioIdParaAtualizacao(usuarioId)
				.filter(integracao -> Boolean.TRUE.equals(integracao.getAtivo()))
				.filter(integracao -> chatId.equals(integracao.getChatId()))
				.ifPresent(this::desativar);
	}

	@Transactional(readOnly = true)
	public Optional<IntegracaoTelegram> buscarAtivaDoUsuario(Long usuarioId) {
		return integracaoRepository.findByUsuarioIdAndAtivoTrue(usuarioId);
	}

	private void desativarDoUsuario(Long usuarioId) {
		integracaoRepository.findByUsuarioIdParaAtualizacao(usuarioId)
				.filter(integracao -> Boolean.TRUE.equals(integracao.getAtivo()))
				.ifPresent(this::desativar);
	}

	private void desativar(IntegracaoTelegram integracao) {
		cancelarPendentes(integracao.getUsuario().getId());
		integracao.setAtivo(false);
		integracao.setDataDesvinculo(LocalDateTime.now(clock));
		integracao.setChatId(null);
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
