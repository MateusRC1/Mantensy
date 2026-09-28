package br.com.autocare.autocare.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.AlertaResponse;
import br.com.autocare.autocare.service.AlertaService;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

	private final AlertaService alertaService;

	public AlertaController(AlertaService alertaService) {
		this.alertaService = alertaService;
	}

	@GetMapping("/por-veiculo/{veiculoId}")
	public List<AlertaResponse> listarAtivosPorVeiculo(@PathVariable Long veiculoId) {
		return alertaService.listarAtivosPorVeiculo(veiculoId);
	}

	@GetMapping("/por-proprietario/{usuarioId}")
	public List<AlertaResponse> listarAtivosPorProprietario(@PathVariable Long usuarioId) {
		return alertaService.listarAtivosPorProprietario(usuarioId);
	}
}
