package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.TokenUsuario;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.FinalidadeTokenUsuario;
import br.com.mantensy.exception.EmailConfirmacaoIndisponivelException;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;
import br.com.mantensy.exception.TokenConfirmacaoEmailInvalidoException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.repository.TokenUsuarioCandidato;
import br.com.mantensy.repository.TokenUsuarioRepository;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class TokenConfirmacaoEmailService {

	private final TokenUsuarioRepository tokenRepository;
	private final UsuarioRepository usuarioRepository;
	private final GeradorTokenConfirmacaoEmail geradorToken;
	private final IdentificadorTokenConfirmacaoEmail identificadorToken;
	private final Clock clock;
	private final long expiracaoHoras;

	public TokenConfirmacaoEmailService(
			TokenUsuarioRepository tokenRepository,
			UsuarioRepository usuarioRepository,
			GeradorTokenConfirmacaoEmail geradorToken,
			IdentificadorTokenConfirmacaoEmail identificadorToken,
			Clock clock,
			@Value("${mantensy.confirmacao-email.expiracao-horas:24}") long expiracaoHoras) {
		if (expiracaoHoras <= 0) {
			throw new IllegalStateException("A expiração da confirmação de e-mail deve ser maior que zero.");
		}
		this.tokenRepository = tokenRepository;
		this.usuarioRepository = usuarioRepository;
		this.geradorToken = geradorToken;
		this.identificadorToken = identificadorToken;
		this.clock = clock;
		this.expiracaoHoras = expiracaoHoras;
	}

	@Transactional
	public TokenGerado gerarParaEnvioCadastro(Long usuarioId, String emailDestino) {
		return gerarParaEnvio(usuarioId, FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO, emailDestino);
	}

	@Transactional
	public TokenGerado gerarParaEnvioAlteracaoEmail(Long usuarioId, String emailDestino) {
		return gerarParaEnvio(usuarioId, FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL, emailDestino);
	}

	private TokenGerado gerarParaEnvio(
			Long usuarioId,
			FinalidadeTokenUsuario finalidade,
			String emailDestino) {
		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(usuarioId)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioId));
		String destinoNormalizado = definirDestino(usuario, finalidade, emailDestino);
		String tokenPuro = geradorToken.gerar();
		LocalDateTime agora = LocalDateTime.now(clock);
		LocalDateTime expiracao = agora.plusHours(expiracaoHoras);
		revogarTokensPendentes(usuarioId, finalidade, agora);

		TokenUsuario token = new TokenUsuario();
		token.setUsuario(usuario);
		token.setTokenHash(identificadorToken.gerarHash(tokenPuro));
		token.setFinalidade(finalidade);
		token.setEmailDestino(destinoNormalizado);
		token.setDataCriacao(agora);
		token.setDataExpiracao(expiracao);
		tokenRepository.save(token);

		return new TokenGerado(tokenPuro, expiracao, expiracaoHoras);
	}

	@Transactional
	public void confirmar(String tokenPuro) {
		String tokenHash = identificadorToken.gerarHash(tokenPuro);
		TokenUsuarioCandidato candidato = tokenRepository.findCandidatoByTokenHash(tokenHash)
				.orElseThrow(TokenConfirmacaoEmailInvalidoException::new);

		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(candidato.getUsuarioId())
				.orElseThrow(TokenConfirmacaoEmailInvalidoException::new);
		TokenUsuario token = tokenRepository.findByIdParaAtualizacao(candidato.getId())
				.orElseThrow(TokenConfirmacaoEmailInvalidoException::new);
		LocalDateTime agora = LocalDateTime.now(clock);

		validarToken(token, agora);
		if (token.getFinalidade() == FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO) {
			confirmarCadastro(usuario, token);
		}
		else if (token.getFinalidade() == FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL) {
			confirmarAlteracaoEmail(usuario, token);
		}
		else {
			throw new TokenConfirmacaoEmailInvalidoException();
		}

		token.setDataUtilizacao(agora);
		revogarOutrosTokens(usuario.getId(), token.getId(), token.getFinalidade(), agora);
	}

	private void validarToken(TokenUsuario token, LocalDateTime agora) {
		if (token.getDataUtilizacao() != null
				|| token.getDataRevogacao() != null
				|| !agora.isBefore(token.getDataExpiracao())) {
			throw new TokenConfirmacaoEmailInvalidoException();
		}
	}

	private void confirmarCadastro(Usuario usuario, TokenUsuario token) {
		if (token.getEmailDestino() == null
				|| !token.getEmailDestino().equals(NormalizadorEmail.normalizar(usuario.getEmail()))) {
			throw new TokenConfirmacaoEmailInvalidoException();
		}
		usuario.setEmailVerificado(true);
	}

	private void confirmarAlteracaoEmail(Usuario usuario, TokenUsuario token) {
		String emailDestino = NormalizadorEmail.normalizar(token.getEmailDestino());
		String emailPendente = NormalizadorEmail.normalizar(usuario.getEmailPendente());
		if (emailDestino == null || !emailDestino.equals(emailPendente)) {
			throw new TokenConfirmacaoEmailInvalidoException();
		}
		if (usuarioRepository.existsByEmailAndIdNot(emailDestino, usuario.getId())) {
			throw new EmailConfirmacaoIndisponivelException();
		}

		usuario.setEmail(emailDestino);
		usuario.setEmailPendente(null);
		usuario.setEmailVerificado(true);
		try {
			usuarioRepository.saveAndFlush(usuario);
		}
		catch (DataIntegrityViolationException exception) {
			throw new EmailConfirmacaoIndisponivelException();
		}
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void revogarTokensPendentesAlteracaoEmail(Long usuarioId) {
		revogarTokensPendentes(
				usuarioId,
				FinalidadeTokenUsuario.CONFIRMACAO_ALTERACAO_EMAIL,
				LocalDateTime.now(clock));
	}

	private String definirDestino(
			Usuario usuario,
			FinalidadeTokenUsuario finalidade,
			String emailDestino) {
		String destinoNormalizado = NormalizadorEmail.normalizar(emailDestino);
		if (finalidade == FinalidadeTokenUsuario.CONFIRMACAO_CADASTRO) {
			String emailAtual = NormalizadorEmail.normalizar(usuario.getEmail());
			if (destinoNormalizado == null) {
				return emailAtual;
			}
			if (!destinoNormalizado.equals(emailAtual)) {
				throw new FalhaPermanenteNotificacaoException("Destino de cadastro desatualizado.");
			}
			return destinoNormalizado;
		}

		String emailPendente = NormalizadorEmail.normalizar(usuario.getEmailPendente());
		if (destinoNormalizado == null || !destinoNormalizado.equals(emailPendente)) {
			throw new FalhaPermanenteNotificacaoException("Solicitação de alteração de e-mail desatualizada.");
		}
		return destinoNormalizado;
	}

	private void revogarTokensPendentes(
			Long usuarioId,
			FinalidadeTokenUsuario finalidade,
			LocalDateTime agora) {
		List<TokenUsuario> tokensPendentes = tokenRepository
				.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
						usuarioId,
						finalidade);
		tokensPendentes.forEach(token -> token.setDataRevogacao(agora));
	}

	private void revogarOutrosTokens(
			Long usuarioId,
			Long tokenUtilizadoId,
			FinalidadeTokenUsuario finalidade,
			LocalDateTime agora) {
		List<TokenUsuario> tokensPendentes = tokenRepository
				.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
						usuarioId,
						finalidade);
		tokensPendentes.stream()
				.filter(token -> !token.getId().equals(tokenUtilizadoId))
				.forEach(token -> token.setDataRevogacao(agora));
	}

	public record TokenGerado(String tokenPuro, LocalDateTime dataExpiracao, long validadeHoras) {
	}
}
