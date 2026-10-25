package br.com.mantensy.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.LoginRequest;
import br.com.mantensy.dto.LoginResponse;
import br.com.mantensy.dto.UsuarioAutenticadoResponse;
import br.com.mantensy.service.AuthService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public LoginResponse autenticar(@Valid @RequestBody LoginRequest request) {
		return authService.autenticar(request);
	}

	@GetMapping("/me")
	public UsuarioAutenticadoResponse buscarUsuarioAutenticado() {
		return authService.buscarUsuarioAutenticado();
	}
}
