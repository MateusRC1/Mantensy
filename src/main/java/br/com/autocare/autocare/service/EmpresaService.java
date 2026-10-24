package br.com.autocare.autocare.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.EmpresaAtualizacaoRequest;
import br.com.autocare.autocare.dto.EmpresaCadastroRequest;
import br.com.autocare.autocare.dto.EmpresaResponse;
import br.com.autocare.autocare.entity.Empresa;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.CnpjJaCadastradoException;
import br.com.autocare.autocare.exception.EmpresaJaCadastradaParaUsuarioException;
import br.com.autocare.autocare.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.autocare.autocare.exception.UsuarioNaoEhEmpresaException;
import br.com.autocare.autocare.repository.EmpresaRepository;

@Service
public class EmpresaService {

	private final EmpresaRepository empresaRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;

	public EmpresaService(
			EmpresaRepository empresaRepository,
			UsuarioAutenticadoService usuarioAutenticadoService) {
		this.empresaRepository = empresaRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
	}

	public EmpresaResponse cadastrar(EmpresaCadastroRequest request) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();

		if (usuario.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new UsuarioNaoEhEmpresaException(usuario.getId());
		}

		String cnpjNormalizado = request.getCnpj().replaceAll("\\D", "");

		if (empresaRepository.existsByUsuarioId(usuario.getId())) {
			throw new EmpresaJaCadastradaParaUsuarioException(usuario.getId());
		}

		if (empresaRepository.existsByCnpj(cnpjNormalizado)) {
			throw new CnpjJaCadastradoException();
		}

		Empresa empresa = new Empresa();
		empresa.setUsuario(usuario);
		empresa.setRazaoSocial(request.getRazaoSocial());
		empresa.setNomeFantasia(request.getNomeFantasia());
		empresa.setCnpj(cnpjNormalizado);
		empresa.setTelefone(request.getTelefone());

		Empresa empresaSalva = empresaRepository.save(empresa);
		return converterParaResponse(empresaSalva);
	}

	@Transactional(readOnly = true)
	public EmpresaResponse buscarMinhaEmpresa() {
		return converterParaResponse(buscarEmpresaDoUsuarioAutenticado());
	}

	@Transactional
	public EmpresaResponse atualizarMinhaEmpresa(EmpresaAtualizacaoRequest request) {
		Empresa empresa = buscarEmpresaDoUsuarioAutenticado();
		empresa.setRazaoSocial(request.getRazaoSocial());
		empresa.setNomeFantasia(request.getNomeFantasia());
		empresa.setTelefone(request.getTelefone());

		return converterParaResponse(empresaRepository.save(empresa));
	}

	private Empresa buscarEmpresaDoUsuarioAutenticado() {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		if (usuario.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new UsuarioNaoEhEmpresaException(usuario.getId());
		}

		return empresaRepository.findByUsuarioId(usuario.getId())
				.orElseThrow(() -> new EmpresaNaoEncontradaParaUsuarioException(usuario.getId()));
	}

	private EmpresaResponse converterParaResponse(Empresa empresa) {
		return new EmpresaResponse(
				empresa.getId(),
				empresa.getUsuario().getId(),
				empresa.getRazaoSocial(),
				empresa.getNomeFantasia(),
				empresa.getCnpj(),
				empresa.getTelefone());
	}
}
