package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.dto.EmpresaCadastroRequest;
import br.com.mantensy.dto.EmpresaAtualizacaoRequest;
import br.com.mantensy.dto.EmpresaResponse;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.CnpjJaCadastradoException;
import br.com.mantensy.exception.EmpresaJaCadastradaParaUsuarioException;
import br.com.mantensy.exception.UsuarioNaoEhEmpresaException;
import br.com.mantensy.repository.EmpresaRepository;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTests {

	@Mock
	private EmpresaRepository empresaRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private EmpresaService empresaService;

	@BeforeEach
	void configurar() {
		empresaService = new EmpresaService(empresaRepository, usuarioAutenticadoService);
	}

	@Test
	void deveCadastrarEmpresaParaUsuarioAutenticadoENormalizarCnpj() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		EmpresaCadastroRequest request = criarRequest();
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.save(any(Empresa.class))).thenAnswer(invocacao -> {
			Empresa empresa = invocacao.getArgument(0);
			empresa.setId(10L);
			return empresa;
		});

		EmpresaResponse response = empresaService.cadastrar(request);

		ArgumentCaptor<Empresa> captor = ArgumentCaptor.forClass(Empresa.class);
		verify(empresaRepository).save(captor.capture());
		assertEquals(usuario, captor.getValue().getUsuario());
		assertEquals("11222333000181", captor.getValue().getCnpj());
		assertEquals(usuario.getId(), response.getUsuarioId());
		verify(empresaRepository).existsByCnpj("11222333000181");
	}

	@Test
	void deveImpedirCnpjDuplicadoAposNormalizacao() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.existsByCnpj("11222333000181")).thenReturn(true);

		assertThrows(CnpjJaCadastradoException.class, () -> empresaService.cadastrar(criarRequest()));

		verify(empresaRepository, never()).save(any());
	}

	@Test
	void deveImpedirProprietarioDeCadastrarEmpresa() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);

		assertThrows(UsuarioNaoEhEmpresaException.class, () -> empresaService.cadastrar(criarRequest()));

		verify(empresaRepository, never()).save(any());
	}

	@Test
	void deveImpedirSegundaEmpresaParaMesmoUsuarioAutenticado() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.existsByUsuarioId(usuario.getId())).thenReturn(true);

		assertThrows(
				EmpresaJaCadastradaParaUsuarioException.class,
				() -> empresaService.cadastrar(criarRequest()));

		verify(empresaRepository, never()).save(any());
	}

	@Test
	void deveConsultarEmpresaDoUsuarioAutenticado() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(usuario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.findByUsuarioId(usuario.getId())).thenReturn(java.util.Optional.of(empresa));

		EmpresaResponse response = empresaService.buscarMinhaEmpresa();

		assertEquals(empresa.getId(), response.getId());
		assertEquals(usuario.getId(), response.getUsuarioId());
		verify(empresaRepository).findByUsuarioId(usuario.getId());
	}

	@Test
	void deveAtualizarDadosEditaveisDaPropriaEmpresaENormalizarCnpj() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(usuario);
		EmpresaAtualizacaoRequest request = new EmpresaAtualizacaoRequest();
		request.setRazaoSocial("  Nova Razão Social Ltda  ");
		request.setNomeFantasia("  Novo Nome  ");
		request.setCnpj("45.723.174/0001-10");
		request.setTelefone("  54111112222  ");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.findByUsuarioId(usuario.getId())).thenReturn(java.util.Optional.of(empresa));
		when(empresaRepository.save(empresa)).thenReturn(empresa);

		EmpresaResponse response = empresaService.atualizarMinhaEmpresa(request);

		assertEquals("Nova Razão Social Ltda", response.getRazaoSocial());
		assertEquals("Novo Nome", response.getNomeFantasia());
		assertEquals("54111112222", response.getTelefone());
		assertEquals("45723174000110", response.getCnpj());
		verify(empresaRepository).findByUsuarioId(usuario.getId());
		verify(empresaRepository).existsByCnpj("45723174000110");
		verify(empresaRepository).save(empresa);
	}

	@Test
	void deveManterProprioCnpjSemConsultarDuplicidade() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(usuario);
		EmpresaAtualizacaoRequest request = criarAtualizacaoRequest("11.222.333/0001-81");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.findByUsuarioId(usuario.getId())).thenReturn(java.util.Optional.of(empresa));
		when(empresaRepository.save(empresa)).thenReturn(empresa);

		EmpresaResponse response = empresaService.atualizarMinhaEmpresa(request);

		assertEquals("11222333000181", response.getCnpj());
		verify(empresaRepository, never()).existsByCnpj(any());
		verify(empresaRepository).save(empresa);
	}

	@Test
	void deveImpedirAtualizacaoParaCnpjDeOutraEmpresa() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(usuario);
		EmpresaAtualizacaoRequest request = criarAtualizacaoRequest("45.723.174/0001-10");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.findByUsuarioId(usuario.getId())).thenReturn(java.util.Optional.of(empresa));
		when(empresaRepository.existsByCnpj("45723174000110")).thenReturn(true);

		assertThrows(CnpjJaCadastradoException.class, () -> empresaService.atualizarMinhaEmpresa(request));

		verify(empresaRepository, never()).save(any());
	}

	private EmpresaCadastroRequest criarRequest() {
		EmpresaCadastroRequest request = new EmpresaCadastroRequest();
		request.setRazaoSocial("Mantensy Serviços Ltda");
		request.setNomeFantasia("Mantensy Serviços");
		request.setCnpj("11.222.333/0001-81");
		request.setTelefone("54999999999");
		return request;
	}

	private EmpresaAtualizacaoRequest criarAtualizacaoRequest(String cnpj) {
		EmpresaAtualizacaoRequest request = new EmpresaAtualizacaoRequest();
		request.setRazaoSocial("Mantensy Serviços Ltda");
		request.setNomeFantasia("Mantensy Serviços");
		request.setCnpj(cnpj);
		request.setTelefone("54999999999");
		return request;
	}

	private Usuario criarUsuario(Long id, TipoUsuario tipoUsuario) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(tipoUsuario);
		return usuario;
	}

	private Empresa criarEmpresa(Usuario usuario) {
		Empresa empresa = new Empresa();
		empresa.setId(10L);
		empresa.setUsuario(usuario);
		empresa.setRazaoSocial("Mantensy Serviços Ltda");
		empresa.setNomeFantasia("Mantensy");
		empresa.setCnpj("11222333000181");
		empresa.setTelefone("54999999999");
		return empresa;
	}
}
