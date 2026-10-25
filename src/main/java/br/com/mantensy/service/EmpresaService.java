package br.com.mantensy.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.EmpresaAtualizacaoRequest;
import br.com.mantensy.dto.EmpresaCadastroRequest;
import br.com.mantensy.dto.EmpresaResponse;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.CnpjJaCadastradoException;
import br.com.mantensy.exception.EmpresaJaCadastradaParaUsuarioException;
import br.com.mantensy.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.mantensy.exception.UsuarioNaoEhEmpresaException;
import br.com.mantensy.repository.EmpresaRepository;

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
