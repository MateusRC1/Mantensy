package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.CadastroPublicoRequest;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.EmpresaRepository;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;

@SpringBootTest
class CadastroPublicoTransacaoIntegracaoTests {

	@Autowired
	private CadastroPublicoService cadastroPublicoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EmpresaRepository empresaRepository;

	@Autowired
	private NotificacaoRepository notificacaoRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	@Transactional
	void devePersistirCadastroValidoDeProprietarioComSenhaEmHash() {
		String email = "proprietario-" + UUID.randomUUID() + "@teste.local";
		CadastroPublicoRequest request = criarUsuarioValido(email, TipoUsuario.PROPRIETARIO);

		var response = cadastroPublicoService.cadastrar(request);

		assertNull(response.getEmpresa());
		var usuario = usuarioRepository.findByEmail(email).orElseThrow();
		assertEquals(TipoUsuario.PROPRIETARIO, usuario.getTipoUsuario());
		assertTrue(Boolean.TRUE.equals(usuario.getAtivo()));
		assertFalse(usuario.isEmailEfetivamenteVerificado());
		assertTrue(passwordEncoder.matches(request.getSenha(), usuario.getSenhaHash()));
		var notificacao = notificacaoRepository.findByUsuarioDestinatarioId(usuario.getId()).getFirst();
		assertEquals(EventoNotificacao.CONFIRMACAO_CADASTRO, notificacao.getEvento());
		assertEquals(StatusNotificacao.PENDENTE, notificacao.getStatus());
	}

	@Test
	@Transactional
	void devePersistirCadastroValidoDeEmpresaComUsuarioVinculado() {
		String email = "empresa-" + UUID.randomUUID() + "@teste.local";
		CadastroPublicoRequest request = criarEmpresaValida(email, "11222333000181");

		var response = cadastroPublicoService.cadastrar(request);

		assertNotNull(response.getEmpresa());
		var usuario = usuarioRepository.findByEmail(email).orElseThrow();
		var empresa = empresaRepository.findByUsuarioId(usuario.getId()).orElseThrow();
		assertEquals(TipoUsuario.EMPRESA, usuario.getTipoUsuario());
		assertFalse(usuario.isEmailEfetivamenteVerificado());
		assertEquals(usuario.getId(), empresa.getUsuario().getId());
		assertEquals(1, notificacaoRepository.findByUsuarioDestinatarioId(usuario.getId()).size());
		assertEquals("11222333000181", empresa.getCnpj());
	}

	@Test
	void deveReverterUsuarioQuandoPersistenciaDaEmpresaFalhar() {
		String identificador = UUID.randomUUID().toString().replace("-", "");
		String email = "rollback-" + identificador + "@teste.local";
		String cnpj = "11222333000181";
		CadastroPublicoRequest request = criarEmpresaValida(email, cnpj);
		request.setRazaoSocial("R".repeat(300));

		assertThrows(DataIntegrityViolationException.class, () -> cadastroPublicoService.cadastrar(request));

		assertFalse(usuarioRepository.findByEmail(email).isPresent());
		assertFalse(empresaRepository.existsByCnpj(cnpj));
		assertEquals(0, notificacaoRepository.count());
	}

	private CadastroPublicoRequest criarEmpresaValida(String email, String cnpj) {
		CadastroPublicoRequest request = criarUsuarioValido(email, TipoUsuario.EMPRESA);
		request.setRazaoSocial("Empresa Rollback Ltda");
		request.setNomeFantasia("Empresa Rollback");
		request.setCnpj(cnpj);
		request.setTelefone("54999999999");
		return request;
	}

	private CadastroPublicoRequest criarUsuarioValido(String email, TipoUsuario tipoUsuario) {
		CadastroPublicoRequest request = new CadastroPublicoRequest();
		request.setNome("Responsável Cadastro");
		request.setEmail(email);
		request.setSenha("senha-segura");
		request.setConfirmacaoSenha("senha-segura");
		request.setTipoUsuario(tipoUsuario);
		return request;
	}
}
