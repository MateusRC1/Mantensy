package br.com.autocare.autocare.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.autocare.autocare.dto.EmpresaAtualizacaoRequest;
import br.com.autocare.autocare.dto.EmpresaCadastroRequest;
import br.com.autocare.autocare.dto.EmpresaResponse;
import br.com.autocare.autocare.service.EmpresaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/empresas")
@PreAuthorize("hasRole('EMPRESA')")
public class EmpresaController {

	private final EmpresaService empresaService;

	public EmpresaController(EmpresaService empresaService) {
		this.empresaService = empresaService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public EmpresaResponse cadastrar(@Valid @RequestBody EmpresaCadastroRequest request) {
		return empresaService.cadastrar(request);
	}

	@GetMapping("/me")
	public EmpresaResponse buscarMinhaEmpresa() {
		return empresaService.buscarMinhaEmpresa();
	}

	@PatchMapping("/me")
	public EmpresaResponse atualizarMinhaEmpresa(@Valid @RequestBody EmpresaAtualizacaoRequest request) {
		return empresaService.atualizarMinhaEmpresa(request);
	}
}
