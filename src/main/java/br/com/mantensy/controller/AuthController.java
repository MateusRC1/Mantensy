package br.com.mantensy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.ConfirmacaoEmailRequest;
import br.com.mantensy.dto.LoginRequest;
import br.com.mantensy.dto.LoginResponse;
import br.com.mantensy.dto.UsuarioAutenticadoResponse;
import br.com.mantensy.service.AuthService;
import br.com.mantensy.service.TokenConfirmacaoEmailService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final TokenConfirmacaoEmailService tokenConfirmacaoEmailService;

	public AuthController(AuthService authService, TokenConfirmacaoEmailService tokenConfirmacaoEmailService) {
		this.authService = authService;
		this.tokenConfirmacaoEmailService = tokenConfirmacaoEmailService;
	}

	@PostMapping("/login")
	public LoginResponse autenticar(@Valid @RequestBody LoginRequest request) {
		return authService.autenticar(request);
	}

	@GetMapping("/me")
	public UsuarioAutenticadoResponse buscarUsuarioAutenticado() {
		return authService.buscarUsuarioAutenticado();
	}

	@PostMapping("/confirmar-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void confirmarEmail(@Valid @RequestBody ConfirmacaoEmailRequest request) {
		tokenConfirmacaoEmailService.confirmar(request.getToken());
	}
}
