package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.dto.CadastroPublicoRequest;
import br.com.mantensy.dto.EmpresaResponse;
import br.com.mantensy.dto.UsuarioResponse;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.CnpjJaCadastradoException;
import br.com.mantensy.exception.ConfirmacaoSenhaInvalidaException;
import br.com.mantensy.exception.DadosEmpresaObrigatoriosException;
import br.com.mantensy.exception.EmailJaCadastradoException;
import br.com.mantensy.exception.TipoUsuarioCadastroNaoPermitidoException;

@ExtendWith(MockitoExtension.class)
class CadastroPublicoServiceTests {

	@Mock
	private UsuarioService usuarioService;

	@Mock
	private EmpresaService empresaService;

	@Mock
	private NotificacaoService notificacaoService;

	private CadastroPublicoService cadastroPublicoService;

	@BeforeEach
	void configurar() {
		cadastroPublicoService = new CadastroPublicoService(
				usuarioService,
				empresaService,
				notificacaoService);
	}

	@Test
	void deveCadastrarProprietarioSemCriarEmpresa() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.PROPRIETARIO);
		Usuario usuario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		when(usuarioService.validarEmailDisponivel(request.getEmail())).thenReturn("usuario@email.com");
		when(usuarioService.criar(
				request.getNome(),
				"usuario@email.com",
				request.getSenha(),
				TipoUsuario.PROPRIETARIO,
				false)).thenReturn(usuario);
		when(usuarioService.converterParaResponse(usuario)).thenReturn(criarUsuarioResponse(usuario));

		var response = cadastroPublicoService.cadastrar(request);

		assertEquals(TipoUsuario.PROPRIETARIO, response.getUsuario().getTipoUsuario());
		assertNull(response.getEmpresa());
		verifyNoInteractions(empresaService);
		verify(notificacaoService).registrarConfirmacaoCadastro(usuario);
	}

	@Test
	void deveRejeitarEmailDuplicadoAntesDePersistirProprietario() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.PROPRIETARIO);
		when(usuarioService.validarEmailDisponivel(request.getEmail()))
				.thenThrow(new EmailJaCadastradoException());

		assertThrows(EmailJaCadastradoException.class, () -> cadastroPublicoService.cadastrar(request));

		verify(usuarioService, never()).criar(
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyBoolean());
		verifyNoInteractions(empresaService);
	}

	@Test
	void deveRejeitarConfirmacaoDiferenteNoCadastroDeProprietario() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.PROPRIETARIO);
		request.setConfirmacaoSenha("outra-senha");

		assertThrows(ConfirmacaoSenhaInvalidaException.class, () -> cadastroPublicoService.cadastrar(request));
		verifyNoInteractions(usuarioService, empresaService);
	}

	@Test
	void deveCadastrarUsuarioEEmpresaComCnpjNormalizado() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.EMPRESA);
		Usuario usuario = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(usuario);
		when(usuarioService.validarEmailDisponivel(request.getEmail())).thenReturn("usuario@email.com");
		when(empresaService.validarCnpjDisponivel(request.getCnpj())).thenReturn("11222333000181");
		when(usuarioService.criar(
				request.getNome(),
				"usuario@email.com",
				request.getSenha(),
				TipoUsuario.EMPRESA,
				false)).thenReturn(usuario);
		when(empresaService.criar(
				usuario,
				request.getRazaoSocial(),
				request.getNomeFantasia(),
				"11222333000181",
				request.getTelefone())).thenReturn(empresa);
		when(usuarioService.converterParaResponse(usuario)).thenReturn(criarUsuarioResponse(usuario));
		when(empresaService.converterParaResponse(empresa)).thenReturn(criarEmpresaResponse(empresa));

		var response = cadastroPublicoService.cadastrar(request);

		assertEquals(TipoUsuario.EMPRESA, response.getUsuario().getTipoUsuario());
		assertEquals("11222333000181", response.getEmpresa().getCnpj());
		assertEquals(usuario.getId(), response.getEmpresa().getUsuarioId());
		verify(notificacaoService).registrarConfirmacaoCadastro(usuario);
	}

	@Test
	void deveRejeitarEmailDuplicadoAntesDeValidarCnpjOuPersistirEmpresa() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.EMPRESA);
		when(usuarioService.validarEmailDisponivel(request.getEmail()))
				.thenThrow(new EmailJaCadastradoException());

		assertThrows(EmailJaCadastradoException.class, () -> cadastroPublicoService.cadastrar(request));

		verifyNoInteractions(empresaService);
		verify(usuarioService, never()).criar(
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyBoolean());
	}

	@Test
	void deveRejeitarCnpjDuplicadoAntesDePersistirUsuario() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.EMPRESA);
		when(usuarioService.validarEmailDisponivel(request.getEmail())).thenReturn("usuario@email.com");
		when(empresaService.validarCnpjDisponivel(request.getCnpj()))
				.thenThrow(new CnpjJaCadastradoException());

		assertThrows(CnpjJaCadastradoException.class, () -> cadastroPublicoService.cadastrar(request));

		verify(usuarioService, never()).criar(
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyBoolean());
	}

	@Test
	void deveRejeitarDadosEmpresariaisAusentes() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.EMPRESA);
		request.setTelefone(null);

		assertThrows(DadosEmpresaObrigatoriosException.class, () -> cadastroPublicoService.cadastrar(request));
		verifyNoInteractions(usuarioService, empresaService);
	}

	@Test
	void deveRejeitarConfirmacaoDiferenteNoCadastroDeEmpresa() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.EMPRESA);
		request.setConfirmacaoSenha("outra-senha");

		assertThrows(ConfirmacaoSenhaInvalidaException.class, () -> cadastroPublicoService.cadastrar(request));
		verifyNoInteractions(usuarioService, empresaService);
	}

	@Test
	void deveRejeitarTipoNuloMesmoForaDaCamadaDeValidacao() {
		CadastroPublicoRequest request = criarRequest(TipoUsuario.PROPRIETARIO);
		request.setTipoUsuario(null);

		assertThrows(TipoUsuarioCadastroNaoPermitidoException.class,
				() -> cadastroPublicoService.cadastrar(request));
		verifyNoInteractions(usuarioService, empresaService);
	}

	private CadastroPublicoRequest criarRequest(TipoUsuario tipoUsuario) {
		CadastroPublicoRequest request = new CadastroPublicoRequest();
		request.setNome("Responsável");
		request.setEmail(" Usuario@Email.COM ");
		request.setSenha("senha-segura");
		request.setConfirmacaoSenha("senha-segura");
		request.setTipoUsuario(tipoUsuario);
		if (tipoUsuario == TipoUsuario.EMPRESA) {
			request.setRazaoSocial("Mantensy Serviços Ltda");
			request.setNomeFantasia("Mantensy Serviços");
			request.setCnpj("11.222.333/0001-81");
			request.setTelefone("54999999999");
		}
		return request;
	}

	private Usuario criarUsuario(Long id, TipoUsuario tipoUsuario) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome("Responsável");
		usuario.setEmail("usuario@email.com");
		usuario.setSenhaHash("hash");
		usuario.setTipoUsuario(tipoUsuario);
		usuario.setAtivo(true);
		return usuario;
	}

	private Empresa criarEmpresa(Usuario usuario) {
		Empresa empresa = new Empresa();
		empresa.setId(10L);
		empresa.setUsuario(usuario);
		empresa.setRazaoSocial("Mantensy Serviços Ltda");
		empresa.setNomeFantasia("Mantensy Serviços");
		empresa.setCnpj("11222333000181");
		empresa.setTelefone("54999999999");
		return empresa;
	}

	private UsuarioResponse criarUsuarioResponse(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getTipoUsuario(),
				usuario.getAtivo());
	}

	private EmpresaResponse criarEmpresaResponse(Empresa empresa) {
		return new EmpresaResponse(
				empresa.getId(),
				empresa.getUsuario().getId(),
				empresa.getRazaoSocial(),
				empresa.getNomeFantasia(),
				empresa.getCnpj(),
				empresa.getTelefone());
	}
}
