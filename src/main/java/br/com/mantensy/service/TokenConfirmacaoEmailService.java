package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.TokenConfirmacaoEmail;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.FinalidadeTokenConfirmacaoEmail;
import br.com.mantensy.exception.TokenConfirmacaoEmailInvalidoException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.repository.TokenConfirmacaoEmailCandidato;
import br.com.mantensy.repository.TokenConfirmacaoEmailRepository;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class TokenConfirmacaoEmailService {

	private final TokenConfirmacaoEmailRepository tokenRepository;
	private final UsuarioRepository usuarioRepository;
	private final GeradorTokenConfirmacaoEmail geradorToken;
	private final IdentificadorTokenConfirmacaoEmail identificadorToken;
	private final Clock clock;
	private final long expiracaoHoras;

	public TokenConfirmacaoEmailService(
			TokenConfirmacaoEmailRepository tokenRepository,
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
	public TokenGerado gerarParaEnvio(Long usuarioId) {
		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(usuarioId)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioId));
		String tokenPuro = geradorToken.gerar();
		LocalDateTime agora = LocalDateTime.now(clock);
		LocalDateTime expiracao = agora.plusHours(expiracaoHoras);

		TokenConfirmacaoEmail token = new TokenConfirmacaoEmail();
		token.setUsuario(usuario);
		token.setTokenHash(identificadorToken.gerarHash(tokenPuro));
		token.setFinalidade(FinalidadeTokenConfirmacaoEmail.CADASTRO);
		token.setDataCriacao(agora);
		token.setDataExpiracao(expiracao);
		tokenRepository.save(token);

		return new TokenGerado(tokenPuro, expiracao, expiracaoHoras);
	}

	@Transactional
	public void confirmar(String tokenPuro) {
		String tokenHash = identificadorToken.gerarHash(tokenPuro);
		TokenConfirmacaoEmailCandidato candidato = tokenRepository.findCandidatoByTokenHash(tokenHash)
				.orElseThrow(TokenConfirmacaoEmailInvalidoException::new);

		Usuario usuario = usuarioRepository.findByIdParaAtualizacao(candidato.getUsuarioId())
				.orElseThrow(TokenConfirmacaoEmailInvalidoException::new);
		TokenConfirmacaoEmail token = tokenRepository.findByIdParaAtualizacao(candidato.getId())
				.orElseThrow(TokenConfirmacaoEmailInvalidoException::new);
		LocalDateTime agora = LocalDateTime.now(clock);

		validarToken(token, agora);
		token.setDataUtilizacao(agora);
		usuario.setEmailVerificado(true);
		revogarOutrosTokens(usuario.getId(), token.getId(), agora);
	}

	private void validarToken(TokenConfirmacaoEmail token, LocalDateTime agora) {
		if (token.getFinalidade() != FinalidadeTokenConfirmacaoEmail.CADASTRO
				|| token.getDataUtilizacao() != null
				|| token.getDataRevogacao() != null
				|| !agora.isBefore(token.getDataExpiracao())) {
			throw new TokenConfirmacaoEmailInvalidoException();
		}
	}

	private void revogarOutrosTokens(Long usuarioId, Long tokenUtilizadoId, LocalDateTime agora) {
		List<TokenConfirmacaoEmail> tokensPendentes = tokenRepository
				.findByUsuarioIdAndFinalidadeAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(
						usuarioId,
						FinalidadeTokenConfirmacaoEmail.CADASTRO);
		tokensPendentes.stream()
				.filter(token -> !token.getId().equals(tokenUtilizadoId))
				.forEach(token -> token.setDataRevogacao(agora));
	}

	public record TokenGerado(String tokenPuro, LocalDateTime dataExpiracao, long validadeHoras) {
	}
}
