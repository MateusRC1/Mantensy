package br.com.mantensy.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.RegistroVeiculoCadastroRequest;
import br.com.mantensy.dto.RegistroVeiculoAprovacaoRequest;
import br.com.mantensy.dto.RegistroVeiculoResponse;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.service.RegistroVeiculoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/registros")
public class RegistroVeiculoController {

	private final RegistroVeiculoService registroVeiculoService;

	public RegistroVeiculoController(RegistroVeiculoService registroVeiculoService) {
		this.registroVeiculoService = registroVeiculoService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('PROPRIETARIO', 'EMPRESA')")
	public RegistroVeiculoResponse cadastrar(@Valid @RequestBody RegistroVeiculoCadastroRequest request) {
		return registroVeiculoService.cadastrar(request);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('PROPRIETARIO', 'EMPRESA')")
	public RegistroVeiculoResponse buscarPorId(@PathVariable Long id) {
		return registroVeiculoService.buscarPorId(id);
	}

	@GetMapping("/por-veiculo/{veiculoId}")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	public List<RegistroVeiculoResponse> listarPorVeiculo(@PathVariable Long veiculoId) {
		return registroVeiculoService.listarPorVeiculo(veiculoId);
	}

	@GetMapping("/pendentes/meus")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	public List<RegistroVeiculoResponse> listarPendentesMeus() {
		return registroVeiculoService.listarPendentesMeus();
	}

	@GetMapping("/enviados/minha-empresa")
	@PreAuthorize("hasRole('EMPRESA')")
	public List<RegistroVeiculoResponse> listarEnviadosPelaMinhaEmpresa(
			@RequestParam(required = false) StatusRegistroVeiculo status) {
		return registroVeiculoService.listarEnviadosPelaMinhaEmpresa(status);
	}

	@PatchMapping("/{id}/aprovar")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	public RegistroVeiculoResponse aprovar(
			@PathVariable Long id,
			@Valid @RequestBody RegistroVeiculoAprovacaoRequest request) {
		return registroVeiculoService.aprovar(id, request);
	}

	@PatchMapping("/{id}/recusar")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	public RegistroVeiculoResponse recusar(@PathVariable Long id) {
		return registroVeiculoService.recusar(id);
	}
}
