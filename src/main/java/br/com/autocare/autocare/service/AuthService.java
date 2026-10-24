package br.com.autocare.autocare.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.LoginRequest;
import br.com.autocare.autocare.dto.LoginResponse;
import br.com.autocare.autocare.dto.UsuarioAutenticadoResponse;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.exception.CredenciaisInvalidasException;
import br.com.autocare.autocare.repository.UsuarioRepository;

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
				usuario.getTipoUsuario());
	}
}
