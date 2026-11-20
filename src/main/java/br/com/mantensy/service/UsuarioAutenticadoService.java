package br.com.mantensy.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import br.com.mantensy.entity.Usuario;
import br.com.mantensy.exception.UsuarioNaoAutenticadoException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class UsuarioAutenticadoService {

	private final UsuarioRepository usuarioRepository;

	public UsuarioAutenticadoService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	public Long getUsuarioId() {
		Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
		if (autenticacao == null
				|| !autenticacao.isAuthenticated()
				|| !(autenticacao instanceof JwtAuthenticationToken autenticacaoJwt)) {
			throw new UsuarioNaoAutenticadoException();
		}
		Jwt jwt = autenticacaoJwt.getToken();

		try {
			return Long.valueOf(jwt.getSubject());
		}
		catch (NumberFormatException | NullPointerException exception) {
			throw new UsuarioNaoAutenticadoException();
		}
	}

	public Usuario getUsuario() {
		Long usuarioId = getUsuarioId();
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioId));
		if (!Boolean.TRUE.equals(usuario.getAtivo())) {
			throw new UsuarioNaoAutenticadoException();
		}
		if (!usuario.isEmailEfetivamenteVerificado()) {
			throw new UsuarioNaoAutenticadoException();
		}
		return usuario;
	}
}
