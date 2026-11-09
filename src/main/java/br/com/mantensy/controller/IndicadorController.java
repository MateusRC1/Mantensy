package br.com.mantensy.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.IndicadoresProprietarioResponse;
import br.com.mantensy.service.IndicadorProprietarioService;

@RestController
@RequestMapping("/api/indicadores")
public class IndicadorController {

	private final IndicadorProprietarioService indicadorProprietarioService;

	public IndicadorController(IndicadorProprietarioService indicadorProprietarioService) {
		this.indicadorProprietarioService = indicadorProprietarioService;
	}

	@GetMapping("/proprietario")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	public IndicadoresProprietarioResponse obterIndicadoresProprietario() {
		return indicadorProprietarioService.obterIndicadores();
	}
}
