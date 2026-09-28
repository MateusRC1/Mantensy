package br.com.autocare.autocare.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.RespostaTransferenciaRequest;
import br.com.autocare.autocare.dto.TransferenciaVeiculoRequest;
import br.com.autocare.autocare.dto.TransferenciaVeiculoResponse;
import br.com.autocare.autocare.service.TransferenciaVeiculoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transferencias")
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
	public TransferenciaVeiculoResponse aceitar(
			@PathVariable Long id,
			@Valid @RequestBody RespostaTransferenciaRequest request) {
		return transferenciaVeiculoService.aceitar(id, request);
	}

	@PatchMapping("/{id}/recusar")
	public TransferenciaVeiculoResponse recusar(
			@PathVariable Long id,
			@Valid @RequestBody RespostaTransferenciaRequest request) {
		return transferenciaVeiculoService.recusar(id, request);
	}

	@PatchMapping("/{id}/cancelar")
	public TransferenciaVeiculoResponse cancelar(
			@PathVariable Long id,
			@Valid @RequestBody RespostaTransferenciaRequest request) {
		return transferenciaVeiculoService.cancelar(id, request);
	}

	@GetMapping("/pendentes/por-destinatario/{usuarioId}")
	public List<TransferenciaVeiculoResponse> listarPendentesPorDestinatario(
			@PathVariable Long usuarioId) {
		return transferenciaVeiculoService.listarPendentesPorDestinatario(usuarioId);
	}
}
