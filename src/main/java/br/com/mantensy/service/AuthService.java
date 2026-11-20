package br.com.mantensy.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.LoginRequest;
import br.com.mantensy.dto.LoginResponse;
import br.com.mantensy.dto.UsuarioAutenticadoResponse;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.exception.CredenciaisInvalidasException;
import br.com.mantensy.exception.EmailNaoVerificadoException;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class AuthService {

	private static final String TIPO_TOKEN = "Bearer";

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;

	public AuthService(
			UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			UsuarioAutenticadoService usuarioAutenticadoService) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
	}

	@Transactional(readOnly = true)
	public LoginResponse autenticar(LoginRequest request) {
		String emailNormalizado = NormalizadorEmail.normalizar(request.getEmail());
		Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
				.orElseThrow(CredenciaisInvalidasException::new);

		if (!Boolean.TRUE.equals(usuario.getAtivo())
				|| !passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash())) {
			throw new CredenciaisInvalidasException();
		}
		if (!usuario.isEmailEfetivamenteVerificado()) {
			throw new EmailNaoVerificadoException();
		}

		String token = jwtService.gerarToken(usuario);
		return new LoginResponse(
				token,
				TIPO_TOKEN,
				jwtService.getExpiracaoEmSegundos(),
				converterParaUsuarioAutenticadoResponse(usuario));
	}

	@Transactional(readOnly = true)
	public UsuarioAutenticadoResponse buscarUsuarioAutenticado() {
		return converterParaUsuarioAutenticadoResponse(usuarioAutenticadoService.getUsuario());
	}

	private UsuarioAutenticadoResponse converterParaUsuarioAutenticadoResponse(Usuario usuario) {
		return new UsuarioAutenticadoResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getEmailPendente(),
				usuario.getTipoUsuario());
	}
}
