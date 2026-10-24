package br.com.autocare.autocare.service;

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

import br.com.autocare.autocare.dto.EmpresaCadastroRequest;
import br.com.autocare.autocare.dto.EmpresaAtualizacaoRequest;
import br.com.autocare.autocare.dto.EmpresaResponse;
import br.com.autocare.autocare.entity.Empresa;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.EmpresaJaCadastradaParaUsuarioException;
import br.com.autocare.autocare.exception.UsuarioNaoEhEmpresaException;
import br.com.autocare.autocare.repository.EmpresaRepository;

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
	void deveAtualizarDadosEditaveisDaPropriaEmpresaSemAlterarCnpj() {
		Usuario usuario = criarUsuario(1L, TipoUsuario.EMPRESA);
		Empresa empresa = criarEmpresa(usuario);
		String cnpjOriginal = empresa.getCnpj();
		EmpresaAtualizacaoRequest request = new EmpresaAtualizacaoRequest();
		request.setRazaoSocial("Nova Razão Social Ltda");
		request.setNomeFantasia("Novo Nome");
		request.setTelefone("54111112222");
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(empresaRepository.findByUsuarioId(usuario.getId())).thenReturn(java.util.Optional.of(empresa));
		when(empresaRepository.save(empresa)).thenReturn(empresa);

		EmpresaResponse response = empresaService.atualizarMinhaEmpresa(request);

		assertEquals("Nova Razão Social Ltda", response.getRazaoSocial());
		assertEquals("Novo Nome", response.getNomeFantasia());
		assertEquals("54111112222", response.getTelefone());
		assertEquals(cnpjOriginal, response.getCnpj());
		verify(empresaRepository).findByUsuarioId(usuario.getId());
		verify(empresaRepository).save(empresa);
	}

	private EmpresaCadastroRequest criarRequest() {
		EmpresaCadastroRequest request = new EmpresaCadastroRequest();
		request.setRazaoSocial("AutoCare Serviços Ltda");
		request.setNomeFantasia("AutoCare Serviços");
		request.setCnpj("11.222.333/0001-81");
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
		empresa.setRazaoSocial("AutoCare Serviços Ltda");
		empresa.setNomeFantasia("AutoCare");
		empresa.setCnpj("11222333000181");
		empresa.setTelefone("54999999999");
		return empresa;
	}
}
