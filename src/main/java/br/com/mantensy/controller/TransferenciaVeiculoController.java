package br.com.mantensy.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.TransferenciaVeiculoRequest;
import br.com.mantensy.dto.TransferenciaVeiculoResponse;
import br.com.mantensy.service.TransferenciaVeiculoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transferencias")
@PreAuthorize("hasRole('PROPRIETARIO')")
public class TransferenciaVeiculoController {

	private final TransferenciaVeiculoService transferenciaVeiculoService;

	public TransferenciaVeiculoController(TransferenciaVeiculoService transferenciaVeiculoService) {
		this.transferenciaVeiculoService = transferenciaVeiculoService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TransferenciaVeiculoResponse solicitar(
			@Valid @RequestBody TransferenciaVeiculoRequest request) {
		return transferenciaVeiculoService.solicitar(request);
	}

	@PatchMapping("/{id}/aceitar")
	public TransferenciaVeiculoResponse aceitar(@PathVariable Long id) {
		return transferenciaVeiculoService.aceitar(id);
	}

	@PatchMapping("/{id}/recusar")
	public TransferenciaVeiculoResponse recusar(@PathVariable Long id) {
		return transferenciaVeiculoService.recusar(id);
	}

	@PatchMapping("/{id}/cancelar")
	public TransferenciaVeiculoResponse cancelar(@PathVariable Long id) {
		return transferenciaVeiculoService.cancelar(id);
	}

	@GetMapping("/pendentes/recebidas")
	public List<TransferenciaVeiculoResponse> listarPendentesRecebidas() {
		return transferenciaVeiculoService.listarPendentesRecebidas();
	}

	@GetMapping("/pendentes/enviadas")
	public List<TransferenciaVeiculoResponse> listarPendentesEnviadas() {
		return transferenciaVeiculoService.listarPendentesEnviadas();
	}

	@GetMapping("/enviadas")
	public List<TransferenciaVeiculoResponse> listarEnviadas() {
		return transferenciaVeiculoService.listarEnviadas();
	}
}
