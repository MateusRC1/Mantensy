package br.com.autocare.autocare.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import br.com.autocare.autocare.dto.UsuarioCadastroRequest;
import br.com.autocare.autocare.dto.UsuarioResponse;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.exception.EmailJaCadastradoException;
import br.com.autocare.autocare.exception.UsuarioNaoEncontradoException;
import br.com.autocare.autocare.repository.UsuarioRepository;

@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
	}

	public UsuarioResponse cadastrar(UsuarioCadastroRequest request) {
		if (usuarioRepository.existsByEmail(request.getEmail())) {
			throw new EmailJaCadastradoException();
		}

		Usuario usuario = new Usuario();
		usuario.setNome(request.getNome());
		usuario.setEmail(request.getEmail());
		usuario.setSenhaHash(passwordEncoder.encode(request.getSenha()));
		usuario.setTipoUsuario(request.getTipoUsuario());
		usuario.setAtivo(true);

		Usuario usuarioSalvo = usuarioRepository.save(usuario);
		return converterParaResponse(usuarioSalvo);
	}

	public UsuarioResponse buscarPorId(Long id) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(id));

		return converterParaResponse(usuario);
	}

	private UsuarioResponse converterParaResponse(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getTipoUsuario(),
				usuario.getAtivo());
	}
}
