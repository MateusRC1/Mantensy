package br.com.autocare.autocare.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.AlteracaoEmailRequest;
import br.com.autocare.autocare.dto.AlteracaoSenhaRequest;
import br.com.autocare.autocare.dto.UsuarioAutenticadoResponse;
import br.com.autocare.autocare.dto.UsuarioCadastroRequest;
import br.com.autocare.autocare.dto.UsuarioPerfilAtualizacaoRequest;
import br.com.autocare.autocare.dto.UsuarioResponse;
import br.com.autocare.autocare.service.UsuarioService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

	private final UsuarioService usuarioService;

	public UsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioResponse cadastrar(@Valid @RequestBody UsuarioCadastroRequest request) {
		return usuarioService.cadastrar(request);
	}

	@PatchMapping("/me")
	public UsuarioAutenticadoResponse atualizarPerfil(
			@Valid @RequestBody UsuarioPerfilAtualizacaoRequest request) {
		return usuarioService.atualizarPerfil(request);
	}

	@PatchMapping("/me/email")
	public UsuarioAutenticadoResponse alterarEmail(@Valid @RequestBody AlteracaoEmailRequest request) {
		return usuarioService.alterarEmail(request);
	}

	@PatchMapping("/me/senha")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void alterarSenha(@Valid @RequestBody AlteracaoSenhaRequest request) {
		usuarioService.alterarSenha(request);
	}
}
