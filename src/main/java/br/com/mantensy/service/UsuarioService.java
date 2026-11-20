package br.com.mantensy.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.AlteracaoEmailRequest;
import br.com.mantensy.dto.AlteracaoSenhaRequest;
import br.com.mantensy.dto.UsuarioAutenticadoResponse;
import br.com.mantensy.dto.UsuarioCadastroRequest;
import br.com.mantensy.dto.UsuarioPerfilAtualizacaoRequest;
import br.com.mantensy.dto.UsuarioResponse;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.ConfirmacaoSenhaInvalidaException;
import br.com.mantensy.exception.EmailJaCadastradoException;
import br.com.mantensy.exception.SenhaAtualInvalidaException;
import br.com.mantensy.exception.TipoUsuarioCadastroNaoPermitidoException;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final UsuarioAutenticadoService usuarioAutenticadoService;

	public UsuarioService(UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			UsuarioAutenticadoService usuarioAutenticadoService) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
	}

	@Transactional
	public UsuarioResponse cadastrar(UsuarioCadastroRequest request) {
		if (request.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new TipoUsuarioCadastroNaoPermitidoException();
		}

		String emailNormalizado = validarEmailDisponivel(request.getEmail());
		Usuario usuarioSalvo = criar(
				request.getNome(),
				emailNormalizado,
				request.getSenha(),
				request.getTipoUsuario(),
				true);
		return converterParaResponse(usuarioSalvo);
	}

	String validarEmailDisponivel(String email) {
		String emailNormalizado = NormalizadorEmail.normalizar(email);
		if (usuarioRepository.existsByEmail(emailNormalizado)) {
			throw new EmailJaCadastradoException();
		}
		return emailNormalizado;
	}

	Usuario criar(
			String nome,
			String emailNormalizado,
			String senha,
			TipoUsuario tipoUsuario,
			boolean emailVerificado) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(emailNormalizado);
		usuario.setSenhaHash(passwordEncoder.encode(senha));
		usuario.setTipoUsuario(tipoUsuario);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(emailVerificado);

		return usuarioRepository.save(usuario);
	}

	@Transactional
	public UsuarioAutenticadoResponse atualizarPerfil(UsuarioPerfilAtualizacaoRequest request) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		usuario.setNome(request.getNome().trim());
		return converterParaUsuarioAutenticadoResponse(usuarioRepository.save(usuario));
	}

	@Transactional
	public UsuarioAutenticadoResponse alterarEmail(AlteracaoEmailRequest request) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		validarSenhaAtual(request.getSenhaAtual(), usuario);

		String novoEmail = NormalizadorEmail.normalizar(request.getNovoEmail());
		String emailAtualNormalizado = NormalizadorEmail.normalizar(usuario.getEmail());
		if (novoEmail.equals(emailAtualNormalizado)) {
			if (!novoEmail.equals(usuario.getEmail())) {
				usuario.setEmail(novoEmail);
				usuarioRepository.save(usuario);
			}
			return converterParaUsuarioAutenticadoResponse(usuario);
		}

		if (usuarioRepository.existsByEmail(novoEmail)) {
			throw new EmailJaCadastradoException();
		}

		usuario.setEmail(novoEmail);
		return converterParaUsuarioAutenticadoResponse(usuarioRepository.save(usuario));
	}

	@Transactional
	public void alterarSenha(AlteracaoSenhaRequest request) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		validarSenhaAtual(request.getSenhaAtual(), usuario);

		if (!request.getNovaSenha().equals(request.getConfirmacaoNovaSenha())) {
			throw new ConfirmacaoSenhaInvalidaException();
		}

		usuario.setSenhaHash(passwordEncoder.encode(request.getNovaSenha()));
		usuarioRepository.save(usuario);
	}

	private void validarSenhaAtual(String senhaAtual, Usuario usuario) {
		if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
			throw new SenhaAtualInvalidaException();
		}
	}

	UsuarioResponse converterParaResponse(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getTipoUsuario(),
				usuario.getAtivo());
	}

	private UsuarioAutenticadoResponse converterParaUsuarioAutenticadoResponse(Usuario usuario) {
		return new UsuarioAutenticadoResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getTipoUsuario());
	}
}
