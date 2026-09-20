package br.com.autocare.autocare.service;

import org.springframework.stereotype.Service;

import br.com.autocare.autocare.dto.EmpresaCadastroRequest;
import br.com.autocare.autocare.dto.EmpresaResponse;
import br.com.autocare.autocare.entity.Empresa;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.CnpjJaCadastradoException;
import br.com.autocare.autocare.exception.EmpresaJaCadastradaParaUsuarioException;
import br.com.autocare.autocare.exception.EmpresaNaoEncontradaException;
import br.com.autocare.autocare.exception.UsuarioNaoEhEmpresaException;
import br.com.autocare.autocare.exception.UsuarioNaoEncontradoException;
import br.com.autocare.autocare.repository.EmpresaRepository;
import br.com.autocare.autocare.repository.UsuarioRepository;

@Service
public class EmpresaService {

	private final EmpresaRepository empresaRepository;
	private final UsuarioRepository usuarioRepository;

	public EmpresaService(EmpresaRepository empresaRepository, UsuarioRepository usuarioRepository) {
		this.empresaRepository = empresaRepository;
		this.usuarioRepository = usuarioRepository;
	}

	public EmpresaResponse cadastrar(EmpresaCadastroRequest request) {
		Usuario usuario = usuarioRepository.findById(request.getUsuarioId())
				.orElseThrow(() -> new UsuarioNaoEncontradoException(request.getUsuarioId()));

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

	public EmpresaResponse buscarPorId(Long id) {
		Empresa empresa = empresaRepository.findById(id)
				.orElseThrow(() -> new EmpresaNaoEncontradaException(id));

		return converterParaResponse(empresa);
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
