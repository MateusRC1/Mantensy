package br.com.autocare.autocare.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.exception.UsuarioNaoAutenticadoException;
import br.com.autocare.autocare.exception.UsuarioNaoEncontradoException;
import br.com.autocare.autocare.repository.UsuarioRepository;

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
		return usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioId));
	}
}
