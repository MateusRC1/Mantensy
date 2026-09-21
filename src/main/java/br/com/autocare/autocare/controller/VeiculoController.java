package br.com.autocare.autocare.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.VeiculoCadastroRequest;
import br.com.autocare.autocare.dto.VeiculoResponse;
import br.com.autocare.autocare.service.VeiculoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/veiculos")
public class VeiculoController {

	private final VeiculoService veiculoService;

	public VeiculoController(VeiculoService veiculoService) {
		this.veiculoService = veiculoService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public VeiculoResponse cadastrar(@Valid @RequestBody VeiculoCadastroRequest request) {
		return veiculoService.cadastrar(request);
	}

	@GetMapping("/{id}")
	public VeiculoResponse buscarPorId(@PathVariable Long id) {
		return veiculoService.buscarPorId(id);
	}

	@GetMapping("/por-usuario/{usuarioId}")
	public List<VeiculoResponse> listarPorProprietario(@PathVariable Long usuarioId) {
		return veiculoService.listarPorProprietario(usuarioId);
	}
}
