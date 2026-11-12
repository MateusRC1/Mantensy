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

	@Transactional
	public EmpresaResponse cadastrar(EmpresaCadastroRequest request) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();

		if (usuario.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new UsuarioNaoEhEmpresaException(usuario.getId());
		}

		String cnpjNormalizado = validarCnpjDisponivel(request.getCnpj());
		Empresa empresaSalva = criar(
				usuario,
				request.getRazaoSocial(),
				request.getNomeFantasia(),
				cnpjNormalizado,
				request.getTelefone());
		return converterParaResponse(empresaSalva);
	}

	String validarCnpjDisponivel(String cnpj) {
		String cnpjNormalizado = normalizarCnpj(cnpj);
		if (empresaRepository.existsByCnpj(cnpjNormalizado)) {
			throw new CnpjJaCadastradoException();
		}
		return cnpjNormalizado;
	}

	Empresa criar(
			Usuario usuario,
			String razaoSocial,
			String nomeFantasia,
			String cnpjNormalizado,
			String telefone) {
		if (usuario.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new UsuarioNaoEhEmpresaException(usuario.getId());
		}
		if (empresaRepository.existsByUsuarioId(usuario.getId())) {
			throw new EmpresaJaCadastradaParaUsuarioException(usuario.getId());
		}

		Empresa empresa = new Empresa();
		empresa.setUsuario(usuario);
		empresa.setRazaoSocial(razaoSocial);
		empresa.setNomeFantasia(nomeFantasia);
		empresa.setCnpj(cnpjNormalizado);
		empresa.setTelefone(telefone);
		return empresaRepository.save(empresa);
	}

	@Transactional(readOnly = true)
	public EmpresaResponse buscarMinhaEmpresa() {
		return converterParaResponse(buscarEmpresaDoUsuarioAutenticado());
	}

	@Transactional
	public EmpresaResponse atualizarMinhaEmpresa(EmpresaAtualizacaoRequest request) {
		Empresa empresa = buscarEmpresaDoUsuarioAutenticado();
		String cnpjNormalizado = normalizarCnpj(request.getCnpj());
		String cnpjAtualNormalizado = normalizarCnpj(empresa.getCnpj());
		if (!cnpjNormalizado.equals(cnpjAtualNormalizado)
				&& empresaRepository.existsByCnpj(cnpjNormalizado)) {
			throw new CnpjJaCadastradoException();
		}

		empresa.setRazaoSocial(request.getRazaoSocial().trim());
		empresa.setNomeFantasia(request.getNomeFantasia().trim());
		empresa.setCnpj(cnpjNormalizado);
		empresa.setTelefone(request.getTelefone().trim());

		return converterParaResponse(empresaRepository.save(empresa));
	}

	private String normalizarCnpj(String cnpj) {
		return cnpj.replaceAll("\\D", "");
	}

	private Empresa buscarEmpresaDoUsuarioAutenticado() {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		if (usuario.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new UsuarioNaoEhEmpresaException(usuario.getId());
		}

		return empresaRepository.findByUsuarioId(usuario.getId())
				.orElseThrow(() -> new EmpresaNaoEncontradaParaUsuarioException(usuario.getId()));
	}

	EmpresaResponse converterParaResponse(Empresa empresa) {
		return new EmpresaResponse(
				empresa.getId(),
				empresa.getUsuario().getId(),
				empresa.getRazaoSocial(),
				empresa.getNomeFantasia(),
				empresa.getCnpj(),
				empresa.getTelefone());
	}
}
