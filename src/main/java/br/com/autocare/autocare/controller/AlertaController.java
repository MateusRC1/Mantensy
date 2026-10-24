package br.com.autocare.autocare.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.AlertaResponse;
import br.com.autocare.autocare.service.AlertaService;

@RestController
@RequestMapping("/api/alertas")
@PreAuthorize("hasRole('PROPRIETARIO')")
public class AlertaController {

	private final AlertaService alertaService;

	public AlertaController(AlertaService alertaService) {
		this.alertaService = alertaService;
	}

	@GetMapping("/por-veiculo/{veiculoId}")
	public List<AlertaResponse> listarAtivosPorVeiculo(@PathVariable Long veiculoId) {
		return alertaService.listarAtivosPorVeiculo(veiculoId);
	}

	@GetMapping("/meus")
	public List<AlertaResponse> listarMeus() {
		return alertaService.listarMeus();
	}
}
