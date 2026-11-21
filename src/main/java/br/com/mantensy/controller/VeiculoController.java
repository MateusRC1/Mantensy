package br.com.mantensy.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import br.com.mantensy.dto.AtualizacaoQuilometragemRequest;
import br.com.mantensy.dto.EncerramentoPropriedadeRequest;
import br.com.mantensy.dto.RegistroQuilometragemResponse;
import br.com.mantensy.dto.VeiculoAtualizacaoRequest;
import br.com.mantensy.dto.VeiculoCadastroRequest;
import br.com.mantensy.dto.VeiculoResponse;
import br.com.mantensy.service.ArmazenamentoFotoVeiculo.ConteudoFotoVeiculo;
import br.com.mantensy.service.EncerramentoPropriedadeService;
import br.com.mantensy.service.FotoVeiculoService;
import br.com.mantensy.service.RegistroQuilometragemService;
import br.com.mantensy.service.VeiculoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/veiculos")
@PreAuthorize("hasRole('PROPRIETARIO')")
public class VeiculoController {

	private final VeiculoService veiculoService;
	private final RegistroQuilometragemService registroQuilometragemService;
	private final EncerramentoPropriedadeService encerramentoPropriedadeService;
	private final FotoVeiculoService fotoVeiculoService;

	public VeiculoController(
			VeiculoService veiculoService,
			RegistroQuilometragemService registroQuilometragemService,
			EncerramentoPropriedadeService encerramentoPropriedadeService,
			FotoVeiculoService fotoVeiculoService) {
		this.veiculoService = veiculoService;
		this.registroQuilometragemService = registroQuilometragemService;
		this.encerramentoPropriedadeService = encerramentoPropriedadeService;
		this.fotoVeiculoService = fotoVeiculoService;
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

	@PatchMapping("/{id}")
	public VeiculoResponse atualizar(
			@PathVariable Long id,
			@Valid @RequestBody VeiculoAtualizacaoRequest request) {
		return veiculoService.atualizar(id, request);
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

	@PatchMapping("/{id}/encerrar-propriedade")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void encerrarPropriedade(
			@PathVariable Long id,
			@Valid @RequestBody EncerramentoPropriedadeRequest request) {
		encerramentoPropriedadeService.encerrar(id, request);
	}

	@PutMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void adicionarOuSubstituirFoto(
			@PathVariable Long id,
			@RequestPart("foto") MultipartFile foto) {
		fotoVeiculoService.adicionarOuSubstituir(id, foto);
	}

	@GetMapping("/{id}/foto")
	public ResponseEntity<byte[]> consultarFoto(@PathVariable Long id) {
		ConteudoFotoVeiculo foto = fotoVeiculoService.consultar(id);
		return ResponseEntity.ok()
				.contentType(foto.tipoConteudo())
				.contentLength(foto.dados().length)
				.cacheControl(CacheControl.noStore())
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"foto-veiculo\"")
				.header("X-Content-Type-Options", "nosniff")
				.body(foto.dados());
	}

	@DeleteMapping("/{id}/foto")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removerFoto(@PathVariable Long id) {
		fotoVeiculoService.remover(id);
	}
}
