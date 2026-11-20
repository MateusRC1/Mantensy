package br.com.mantensy.service;

import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.CadastroPublicoRequest;
import br.com.mantensy.dto.CadastroPublicoResponse;
import br.com.mantensy.dto.EmpresaResponse;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.ConfirmacaoSenhaInvalidaException;
import br.com.mantensy.exception.DadosEmpresaObrigatoriosException;
import br.com.mantensy.exception.TipoUsuarioCadastroNaoPermitidoException;

@Service
public class CadastroPublicoService {

	private final UsuarioService usuarioService;
	private final EmpresaService empresaService;
	private final NotificacaoService notificacaoService;

	public CadastroPublicoService(
			UsuarioService usuarioService,
			EmpresaService empresaService,
			NotificacaoService notificacaoService) {
		this.usuarioService = usuarioService;
		this.empresaService = empresaService;
		this.notificacaoService = notificacaoService;
	}

	@Transactional
	public CadastroPublicoResponse cadastrar(CadastroPublicoRequest request) {
		validarTipoUsuario(request.getTipoUsuario());
		validarConfirmacaoSenha(request);
		if (request.getTipoUsuario() == TipoUsuario.EMPRESA && !request.isDadosEmpresaValidos()) {
			throw new DadosEmpresaObrigatoriosException();
		}

		String emailNormalizado = usuarioService.validarEmailDisponivel(request.getEmail());
		String cnpjNormalizado = null;
		if (request.getTipoUsuario() == TipoUsuario.EMPRESA) {
			cnpjNormalizado = empresaService.validarCnpjDisponivel(request.getCnpj());
		}

		Usuario usuario = usuarioService.criar(
				request.getNome(),
				emailNormalizado,
				request.getSenha(),
				request.getTipoUsuario(),
				false);

		EmpresaResponse empresaResponse = null;
		if (request.getTipoUsuario() == TipoUsuario.EMPRESA) {
			Empresa empresa = empresaService.criar(
					usuario,
					request.getRazaoSocial(),
					request.getNomeFantasia(),
					cnpjNormalizado,
					request.getTelefone());
			empresaResponse = empresaService.converterParaResponse(empresa);
		}

		notificacaoService.registrarConfirmacaoCadastro(usuario);

		return new CadastroPublicoResponse(
				usuarioService.converterParaResponse(usuario),
				empresaResponse);
	}

	private void validarTipoUsuario(TipoUsuario tipoUsuario) {
		if (tipoUsuario != TipoUsuario.PROPRIETARIO && tipoUsuario != TipoUsuario.EMPRESA) {
			throw new TipoUsuarioCadastroNaoPermitidoException();
		}
	}

	private void validarConfirmacaoSenha(CadastroPublicoRequest request) {
		if (!Objects.equals(request.getSenha(), request.getConfirmacaoSenha())) {
			throw new ConfirmacaoSenhaInvalidaException();
		}
	}
}
