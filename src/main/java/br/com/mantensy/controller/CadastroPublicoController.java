package br.com.mantensy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.CadastroPublicoRequest;
import br.com.mantensy.dto.CadastroPublicoResponse;
import br.com.mantensy.service.CadastroPublicoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cadastros")
public class CadastroPublicoController {

	private final CadastroPublicoService cadastroPublicoService;

	public CadastroPublicoController(CadastroPublicoService cadastroPublicoService) {
		this.cadastroPublicoService = cadastroPublicoService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CadastroPublicoResponse cadastrar(@Valid @RequestBody CadastroPublicoRequest request) {
		return cadastroPublicoService.cadastrar(request);
	}
}
