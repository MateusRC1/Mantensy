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
import br.com.mantensy.dto.MensagemResponse;
import br.com.mantensy.dto.ReenvioConfirmacaoEmailRequest;
import br.com.mantensy.dto.UsuarioAutenticadoResponse;
import br.com.mantensy.service.AuthService;
import br.com.mantensy.service.ReenvioConfirmacaoEmailService;
import br.com.mantensy.service.TokenConfirmacaoEmailService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final TokenConfirmacaoEmailService tokenConfirmacaoEmailService;
	private final ReenvioConfirmacaoEmailService reenvioConfirmacaoEmailService;

	public AuthController(
			AuthService authService,
			TokenConfirmacaoEmailService tokenConfirmacaoEmailService,
			ReenvioConfirmacaoEmailService reenvioConfirmacaoEmailService) {
		this.authService = authService;
		this.tokenConfirmacaoEmailService = tokenConfirmacaoEmailService;
		this.reenvioConfirmacaoEmailService = reenvioConfirmacaoEmailService;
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

	@PostMapping("/reenviar-confirmacao")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public MensagemResponse reenviarConfirmacao(
			@Valid @RequestBody ReenvioConfirmacaoEmailRequest request) {
		reenvioConfirmacaoEmailService.solicitar(request.getEmail());
		return new MensagemResponse(
				"Se houver uma conta pendente de confirmação para este e-mail, uma nova mensagem será enviada.");
	}
}
