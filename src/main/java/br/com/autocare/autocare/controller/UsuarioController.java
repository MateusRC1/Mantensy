package br.com.autocare.autocare.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.UsuarioCadastroRequest;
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

	@GetMapping("/{id}")
	public UsuarioResponse buscarPorId(@PathVariable Long id) {
		return usuarioService.buscarPorId(id);
	}
}
