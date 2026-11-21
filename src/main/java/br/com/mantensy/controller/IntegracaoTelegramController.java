package br.com.mantensy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.StatusIntegracaoTelegramResponse;
import br.com.mantensy.dto.VinculoTelegramResponse;
import br.com.mantensy.service.IntegracaoTelegramService;

@RestController
@RequestMapping("/api/usuarios/me/telegram")
@PreAuthorize("hasRole('PROPRIETARIO')")
public class IntegracaoTelegramController {

	private final IntegracaoTelegramService integracaoTelegramService;

	public IntegracaoTelegramController(IntegracaoTelegramService integracaoTelegramService) {
		this.integracaoTelegramService = integracaoTelegramService;
	}

	@PostMapping("/vinculo")
	public VinculoTelegramResponse gerarVinculo() {
		return integracaoTelegramService.gerarVinculo();
	}

	@GetMapping
	public StatusIntegracaoTelegramResponse consultarStatus() {
		return integracaoTelegramService.consultarStatus();
	}

	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void desconectar() {
		integracaoTelegramService.desconectarUsuarioAutenticado();
	}
}
