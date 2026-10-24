package br.com.autocare.autocare.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.AtualizacaoQuilometragemRequest;
import br.com.autocare.autocare.dto.RegistroQuilometragemResponse;
import br.com.autocare.autocare.dto.VeiculoCadastroRequest;
import br.com.autocare.autocare.dto.VeiculoResponse;
import br.com.autocare.autocare.service.RegistroQuilometragemService;
import br.com.autocare.autocare.service.VeiculoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/veiculos")
@PreAuthorize("hasRole('PROPRIETARIO')")
public class VeiculoController {

	private final VeiculoService veiculoService;
	private final RegistroQuilometragemService registroQuilometragemService;

	public VeiculoController(
			VeiculoService veiculoService,
			RegistroQuilometragemService registroQuilometragemService) {
		this.veiculoService = veiculoService;
		this.registroQuilometragemService = registroQuilometragemService;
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

	@GetMapping("/meus")
	public List<VeiculoResponse> listarMeus() {
		return veiculoService.listarMeus();
	}

	@PatchMapping("/{id}/quilometragem")
	public RegistroQuilometragemResponse atualizarQuilometragem(
			@PathVariable Long id,
			@Valid @RequestBody AtualizacaoQuilometragemRequest request) {
		return registroQuilometragemService.atualizarManualmente(id, request);
	}

	@GetMapping("/{id}/quilometragens")
	public List<RegistroQuilometragemResponse> listarQuilometragens(@PathVariable Long id) {
		return registroQuilometragemService.listarPorVeiculo(id);
	}
}
