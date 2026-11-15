package br.com.mantensy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.mantensy.dto.AutorizacaoOficinaGeradaResponse;
import br.com.mantensy.dto.AutorizacaoOficinaValidacaoRequest;
import br.com.mantensy.dto.HistoricoManutencoesEmpresaResponse;
import br.com.mantensy.dto.VeiculoAutorizadoResponse;
import br.com.mantensy.service.AutorizacaoOficinaService;
import br.com.mantensy.service.HistoricoManutencaoEmpresaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class AutorizacaoOficinaController {

	private final AutorizacaoOficinaService autorizacaoOficinaService;
	private final HistoricoManutencaoEmpresaService historicoManutencaoEmpresaService;

	public AutorizacaoOficinaController(
			AutorizacaoOficinaService autorizacaoOficinaService,
			HistoricoManutencaoEmpresaService historicoManutencaoEmpresaService) {
		this.autorizacaoOficinaService = autorizacaoOficinaService;
		this.historicoManutencaoEmpresaService = historicoManutencaoEmpresaService;
	}

	@PostMapping("/veiculos/{veiculoId}/autorizacoes-oficina")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('PROPRIETARIO')")
	public AutorizacaoOficinaGeradaResponse gerar(@PathVariable Long veiculoId) {
		return autorizacaoOficinaService.gerar(veiculoId);
	}

	@PostMapping("/autorizacoes-oficina/validar")
	@PreAuthorize("hasRole('EMPRESA')")
	public VeiculoAutorizadoResponse validar(
			@Valid @RequestBody AutorizacaoOficinaValidacaoRequest request) {
		return autorizacaoOficinaService.validar(request.getCodigo());
	}

	@PostMapping("/autorizacoes-oficina/historico")
	@PreAuthorize("hasRole('EMPRESA')")
	public HistoricoManutencoesEmpresaResponse consultarHistorico(
			@Valid @RequestBody AutorizacaoOficinaValidacaoRequest request) {
		return historicoManutencaoEmpresaService.consultar(request.getCodigo());
	}
}
