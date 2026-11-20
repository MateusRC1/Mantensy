package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.mantensy.dto.AlteracaoEmailRequest;
import br.com.mantensy.dto.AlteracaoSenhaRequest;
import br.com.mantensy.dto.UsuarioCadastroRequest;
import br.com.mantensy.dto.UsuarioPerfilAtualizacaoRequest;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.ConfirmacaoSenhaInvalidaException;
import br.com.mantensy.exception.EmailJaCadastradoException;
import br.com.mantensy.exception.EmailAlteracaoInvalidaException;
import br.com.mantensy.exception.SenhaAtualInvalidaException;
import br.com.mantensy.exception.TipoUsuarioCadastroNaoPermitidoException;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTests {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private NotificacaoService notificacaoService;

	@Mock
	private TokenConfirmacaoEmailService tokenConfirmacaoEmailService;

	private UsuarioService usuarioService;

	@BeforeEach
	void configurar() {
		usuarioService = new UsuarioService(
				usuarioRepository,
				passwordEncoder,
				usuarioAutenticadoService,
				notificacaoService,
				tokenConfirmacaoEmailService);
	}

	@Test
	void deveNormalizarEmailAoCadastrarUsuario() {
		UsuarioCadastroRequest request = new UsuarioCadastroRequest();
		request.setNome("Mateus");
		request.setEmail(" Mateus@Email.COM ");
		request.setSenha("senha-segura");
		request.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		when(passwordEncoder.encode(request.getSenha())).thenReturn("hash");
		when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> {
			Usuario usuario = invocacao.getArgument(0);
			usuario.setId(1L);
			return usuario;
		});

		var response = usuarioService.cadastrar(request);

		verify(usuarioRepository).existsByEmail("mateus@email.com");
		ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarioRepository).save(usuarioCaptor.capture());
		assertEquals("mateus@email.com", response.getEmail());
		assertEquals("hash", usuarioCaptor.getValue().getSenhaHash());
		assertEquals(TipoUsuario.PROPRIETARIO, usuarioCaptor.getValue().getTipoUsuario());
		assertEquals(true, usuarioCaptor.getValue().getAtivo());
		assertEquals(true, usuarioCaptor.getValue().getEmailVerificado());
	}

	@Test
	void deveImpedirCadastroEmpresarialPeloFluxoAntigo() {
		UsuarioCadastroRequest request = new UsuarioCadastroRequest();
		request.setNome("Empresa Incompleta");
		request.setEmail("empresa@email.com");
		request.setSenha("senha-segura");
		request.setTipoUsuario(TipoUsuario.EMPRESA);

		assertThrows(TipoUsuarioCadastroNaoPermitidoException.class, () -> usuarioService.cadastrar(request));

		verify(usuarioRepository, never()).save(any());
		verify(passwordEncoder, never()).encode(any());
	}

	@Test
	void deveAtualizarSomenteNomeDoUsuarioAutenticado() {
		Usuario usuario = criarUsuario();
		UsuarioPerfilAtualizacaoRequest request = new UsuarioPerfilAtualizacaoRequest();
		request.setNome("Novo Nome");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(usuarioRepository.save(usuario)).thenReturn(usuario);

		var response = usuarioService.atualizarPerfil(request);

		assertEquals("Novo Nome", response.getNome());
		assertEquals("usuario@email.com", response.getEmail());
		assertSame(TipoUsuario.PROPRIETARIO, response.getTipoUsuario());
		assertEquals(true, usuario.getAtivo());
	}

	@Test
	void deveRemoverEspacosExternosAoAtualizarNome() {
		Usuario usuario = criarUsuario();
		UsuarioPerfilAtualizacaoRequest request = new UsuarioPerfilAtualizacaoRequest();
		request.setNome("  Novo Nome  ");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(usuarioRepository.save(usuario)).thenReturn(usuario);

		var response = usuarioService.atualizarPerfil(request);

		assertEquals("Novo Nome", usuario.getNome());
		assertEquals("Novo Nome", response.getNome());
	}

	@Test
	void deveAtualizarNomeDaEmpresaSemAlterarIdentidadeTipoOuStatus() {
		Usuario usuario = criarUsuario();
		usuario.setTipoUsuario(TipoUsuario.EMPRESA);
		UsuarioPerfilAtualizacaoRequest request = new UsuarioPerfilAtualizacaoRequest();
		request.setNome("Responsável Atualizado");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(usuarioRepository.save(usuario)).thenReturn(usuario);

		var response = usuarioService.atualizarPerfil(request);

		assertEquals(1L, usuario.getId());
		assertEquals("Responsável Atualizado", response.getNome());
		assertSame(TipoUsuario.EMPRESA, usuario.getTipoUsuario());
		assertEquals(true, usuario.getAtivo());
	}

	@Test
	void deveCriarEmailPendenteSemAlterarEmailAtual() {
		Usuario usuario = criarUsuario();
		AlteracaoEmailRequest request = criarAlteracaoEmail(" Novo@Email.COM ", "senha-atual");
		prepararUsuarioAutenticado(usuario);
		when(passwordEncoder.matches("senha-atual", usuario.getSenhaHash())).thenReturn(true);
		when(usuarioRepository.save(usuario)).thenReturn(usuario);

		var response = usuarioService.alterarEmail(request);

		verify(usuarioRepository).existsByEmailAndIdNot("novo@email.com", 1L);
		verify(tokenConfirmacaoEmailService).revogarTokensPendentesAlteracaoEmail(1L);
		verify(notificacaoService).registrarConfirmacaoAlteracaoEmail(usuario, "novo@email.com");
		assertEquals("usuario@email.com", usuario.getEmail());
		assertEquals("novo@email.com", usuario.getEmailPendente());
		assertEquals("usuario@email.com", response.getUsuario().getEmail());
		assertEquals("novo@email.com", response.getUsuario().getEmailPendente());
		assertEquals("Enviamos uma confirmação para o novo endereço de e-mail.", response.getMensagem());
	}

	@Test
	void deveRejeitarQuandoNovoEmailEhIgualAoAtual() {
		Usuario usuario = criarUsuario();
		AlteracaoEmailRequest request = criarAlteracaoEmail(" USUARIO@EMAIL.COM ", "senha-atual");
		prepararUsuarioAutenticado(usuario);
		when(passwordEncoder.matches("senha-atual", usuario.getSenhaHash())).thenReturn(true);

		assertThrows(EmailAlteracaoInvalidaException.class, () -> usuarioService.alterarEmail(request));

		verify(usuarioRepository, never()).existsByEmailAndIdNot(any(), any());
		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void deveImpedirAlteracaoParaEmailJaCadastrado() {
		Usuario usuario = criarUsuario();
		AlteracaoEmailRequest request = criarAlteracaoEmail("outro@email.com", "senha-atual");
		prepararUsuarioAutenticado(usuario);
		when(passwordEncoder.matches("senha-atual", usuario.getSenhaHash())).thenReturn(true);
		when(usuarioRepository.existsByEmailAndIdNot("outro@email.com", 1L)).thenReturn(true);

		assertThrows(EmailJaCadastradoException.class, () -> usuarioService.alterarEmail(request));
		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void deveImpedirAlteracaoDeEmailComSenhaAtualInvalida() {
		Usuario usuario = criarUsuario();
		AlteracaoEmailRequest request = criarAlteracaoEmail("novo@email.com", "senha-incorreta");
		prepararUsuarioAutenticado(usuario);
		when(passwordEncoder.matches("senha-incorreta", usuario.getSenhaHash())).thenReturn(false);

		assertThrows(SenhaAtualInvalidaException.class, () -> usuarioService.alterarEmail(request));
		verify(usuarioRepository, never()).existsByEmailAndIdNot(any(), any());
		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void deveAlterarSenhaArmazenandoSomenteONovoHash() {
		Usuario usuario = criarUsuario();
		AlteracaoSenhaRequest request = criarAlteracaoSenha("senha-atual", "nova-senha", "nova-senha");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(passwordEncoder.matches("senha-atual", usuario.getSenhaHash())).thenReturn(true);
		when(passwordEncoder.encode("nova-senha")).thenReturn("novo-hash");
		when(usuarioRepository.save(usuario)).thenReturn(usuario);

		usuarioService.alterarSenha(request);

		assertEquals("novo-hash", usuario.getSenhaHash());
		verify(passwordEncoder).encode("nova-senha");
		verify(usuarioRepository).save(usuario);
	}

	@Test
	void deveImpedirAlteracaoQuandoConfirmacaoDaNovaSenhaDivergir() {
		Usuario usuario = criarUsuario();
		AlteracaoSenhaRequest request = criarAlteracaoSenha("senha-atual", "nova-senha", "outra-senha");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(passwordEncoder.matches("senha-atual", usuario.getSenhaHash())).thenReturn(true);

		assertThrows(ConfirmacaoSenhaInvalidaException.class, () -> usuarioService.alterarSenha(request));
		assertEquals("hash-atual", usuario.getSenhaHash());
		verify(passwordEncoder, never()).encode(any());
		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void deveImpedirAlteracaoDeSenhaComSenhaAtualInvalida() {
		Usuario usuario = criarUsuario();
		AlteracaoSenhaRequest request = criarAlteracaoSenha("incorreta", "nova-senha", "nova-senha");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(passwordEncoder.matches("incorreta", usuario.getSenhaHash())).thenReturn(false);

		assertThrows(SenhaAtualInvalidaException.class, () -> usuarioService.alterarSenha(request));
		verify(passwordEncoder, never()).encode(any());
		verify(usuarioRepository, never()).save(any());
	}

	private Usuario criarUsuario() {
		Usuario usuario = new Usuario();
		usuario.setId(1L);
		usuario.setNome("Usuário");
		usuario.setEmail("usuario@email.com");
		usuario.setSenhaHash("hash-atual");
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		return usuario;
	}

	private void prepararUsuarioAutenticado(Usuario usuario) {
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(usuarioRepository.findByIdParaAtualizacao(usuario.getId())).thenReturn(Optional.of(usuario));
	}

	private AlteracaoEmailRequest criarAlteracaoEmail(String novoEmail, String senhaAtual) {
		AlteracaoEmailRequest request = new AlteracaoEmailRequest();
		request.setNovoEmail(novoEmail);
		request.setSenhaAtual(senhaAtual);
		return request;
	}

	private AlteracaoSenhaRequest criarAlteracaoSenha(
			String senhaAtual,
			String novaSenha,
			String confirmacao) {
		AlteracaoSenhaRequest request = new AlteracaoSenhaRequest();
		request.setSenhaAtual(senhaAtual);
		request.setNovaSenha(novaSenha);
		request.setConfirmacaoNovaSenha(confirmacao);
		return request;
	}
}
