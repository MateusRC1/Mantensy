package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.mantensy.dto.AutorizacaoOficinaGeradaResponse;
import br.com.mantensy.dto.VeiculoAutorizadoResponse;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.TipoCombustivel;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.CodigoAutorizacaoInvalidoException;
import br.com.mantensy.exception.UsuarioNaoAutenticadoException;
import br.com.mantensy.repository.AutorizacaoOficinaCandidata;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class AutorizacaoOficinaServiceTests {

	@Mock
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private GeradorCodigoAutorizacao geradorCodigoAutorizacao;

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
	private final IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao =
			new IdentificadorCodigoAutorizacao("segredo-de-testes-autorizacao-oficina");
	private AutorizacaoOficinaService service;

	@BeforeEach
	void configurar() {
		service = new AutorizacaoOficinaService(
				autorizacaoOficinaRepository,
				veiculoRepository,
				propriedadeVeiculoRepository,
				usuarioAutenticadoService,
				passwordEncoder,
				geradorCodigoAutorizacao,
				identificadorCodigoAutorizacao);
	}

	@Test
	void deveGerarCodigoSomenteParaProprietarioAtualEArmazenarApenasHash() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		prepararProprietarioAtual(veiculo, proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(autorizacaoOficinaRepository
				.findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNullAndDataExpiracaoAfter(
						any(), any())).thenReturn(List.of());
		when(geradorCodigoAutorizacao.gerar()).thenReturn("K7M4P2XR");
		when(autorizacaoOficinaRepository.findCandidatasLegadas()).thenReturn(List.of());
		when(autorizacaoOficinaRepository.existsByCodigoIdentificador(any())).thenReturn(false);
		when(autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				any(), any(), any(), any(), any(), any())).thenReturn(true);

		AutorizacaoOficinaGeradaResponse response = service.gerar(veiculo.getId());

		assertTrue(response.codigo().matches("[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{8}"));
		assertTrue(response.dataExpiracao().isAfter(LocalDateTime.now().plusMinutes(29)));
		ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<String> identificadorCaptor = ArgumentCaptor.forClass(String.class);
		verify(autorizacaoOficinaRepository).inserirSeIdentificadorDisponivel(
				eq(veiculo.getId()),
				eq(proprietario.getId()),
				hashCaptor.capture(),
				identificadorCaptor.capture(),
				any(),
				any());
		assertNotEquals(response.codigo(), hashCaptor.getValue());
		assertNotEquals(response.codigo(), identificadorCaptor.getValue());
		assertTrue(passwordEncoder.matches(response.codigo(), hashCaptor.getValue()));
		assertEquals(64, identificadorCaptor.getValue().length());
	}

	@Test
	void deveRevogarCodigoAnteriorAoGerarNovo() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		AutorizacaoOficina anterior = criarAutorizacao("K7M4P2XR", veiculo, proprietario);
		prepararProprietarioAtual(veiculo, proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(autorizacaoOficinaRepository
				.findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNullAndDataExpiracaoAfter(
						any(), any())).thenReturn(List.of(anterior));
		when(geradorCodigoAutorizacao.gerar()).thenReturn("K7M4P2XR");
		when(autorizacaoOficinaRepository.findCandidatasLegadas()).thenReturn(List.of());
		when(autorizacaoOficinaRepository.existsByCodigoIdentificador(any())).thenReturn(false);
		when(autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				any(), any(), any(), any(), any(), any())).thenReturn(true);

		service.gerar(veiculo.getId());

		assertTrue(anterior.getDataRevogacao() != null);
		verify(autorizacaoOficinaRepository).saveAll(List.of(anterior));
	}

	@Test
	void deveNegarGeracaoPorQuemNaoEhProprietarioAtual() {
		Veiculo veiculo = criarVeiculo();
		Usuario autenticado = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario proprietarioAtual = criarUsuario(2L, TipoUsuario.PROPRIETARIO);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(autenticado);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		prepararProprietarioAtual(veiculo, proprietarioAtual);

		assertThrows(AcessoNegadoException.class, () -> service.gerar(veiculo.getId()));
		verify(autorizacaoOficinaRepository, never()).save(any());
		verify(autorizacaoOficinaRepository, never()).inserirSeIdentificadorDisponivel(
				any(), any(), any(), any(), any(), any());
	}

	@Test
	void deveGerarSegundoCodigoSemPersistirIdentificadorJaExistente() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		prepararGeracao(veiculo, proprietario);
		when(autorizacaoOficinaRepository.findCandidatasLegadas()).thenReturn(List.of());
		String identificadorExistente = identificadorCodigoAutorizacao.gerar("K7M4P2XR");
		String identificadorNovo = identificadorCodigoAutorizacao.gerar("F8Q3T7XP");
		when(geradorCodigoAutorizacao.gerar()).thenReturn("K7M4P2XR", "F8Q3T7XP");
		when(autorizacaoOficinaRepository.existsByCodigoIdentificador(identificadorExistente))
				.thenReturn(true);
		when(autorizacaoOficinaRepository.existsByCodigoIdentificador(identificadorNovo))
				.thenReturn(false);
		when(autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				any(), any(), any(), eq(identificadorNovo), any(), any())).thenReturn(true);

		AutorizacaoOficinaGeradaResponse response = service.gerar(veiculo.getId());

		assertEquals("F8Q3T7XP", response.codigo());
		assertNotEquals(identificadorExistente, identificadorNovo);
		verify(geradorCodigoAutorizacao, times(2)).gerar();
		verify(autorizacaoOficinaRepository, never()).inserirSeIdentificadorDisponivel(
				any(), any(), any(), eq(identificadorExistente), any(), any());
		verify(autorizacaoOficinaRepository).inserirSeIdentificadorDisponivel(
				any(), any(), any(), eq(identificadorNovo), any(), any());
	}

	@Test
	void deveEvitarReutilizarCodigoDeAutorizacaoLegadaSemIdentificador() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		prepararGeracao(veiculo, proprietario);
		AutorizacaoOficina legada = criarAutorizacao("K7M4P2XR", veiculo, proprietario);
		legada.setCodigoIdentificador(null);
		when(autorizacaoOficinaRepository.findCandidatasLegadas())
				.thenReturn(List.of(criarCandidata(legada)));
		when(geradorCodigoAutorizacao.gerar()).thenReturn("K7M4P2XR", "R7M4P2XK");
		when(autorizacaoOficinaRepository.existsByCodigoIdentificador(any())).thenReturn(false);
		when(autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				any(), any(), any(), any(), any(), any())).thenReturn(true);

		AutorizacaoOficinaGeradaResponse response = service.gerar(veiculo.getId());

		assertEquals("R7M4P2XK", response.codigo());
		verify(geradorCodigoAutorizacao, times(2)).gerar();
	}

	@Test
	void deveRepetirGeracaoQuandoBancoDetectaColisaoConcorrente() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		prepararGeracao(veiculo, proprietario);
		when(autorizacaoOficinaRepository.findCandidatasLegadas()).thenReturn(List.of());
		when(geradorCodigoAutorizacao.gerar()).thenReturn("K7M4P2XR", "R7M4P2XK");
		when(autorizacaoOficinaRepository.existsByCodigoIdentificador(any())).thenReturn(false);
		when(autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
				any(), any(), any(), any(), any(), any())).thenReturn(false, true);

		AutorizacaoOficinaGeradaResponse response = service.gerar(veiculo.getId());

		assertEquals("R7M4P2XK", response.codigo());
		verify(autorizacaoOficinaRepository, times(2)).inserirSeIdentificadorDisponivel(
				any(), any(), any(), any(), any(), any());
	}

	@Test
	void deveValidarCodigoParaEmpresaSemConsumiLoERetornarDadosMinimos() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		AutorizacaoOficina autorizacao = criarAutorizacao("K7M4P2XR", veiculo, proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(autorizacaoOficinaRepository.findByCodigoIdentificador(autorizacao.getCodigoIdentificador()))
				.thenReturn(Optional.of(autorizacao));
		prepararProprietarioAtual(veiculo, proprietario);

		VeiculoAutorizadoResponse response = service.validar(" k7m4p2xr ");

		assertEquals("Volkswagen", response.marca());
		assertEquals("Polo", response.modelo());
		assertEquals("ABC1D23", response.placa());
		assertEquals(2022, response.ano());
		assertEquals(TipoCombustivel.FLEX, response.tipoCombustivel());
		assertNull(autorizacao.getDataUtilizacao());
		verify(autorizacaoOficinaRepository, never()).save(any());
	}

	@Test
	void devePermitirQueDuasEmpresasConsultemOMesmoCodigoSemVinculoOuConsumo() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario primeiraEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Usuario segundaEmpresa = criarUsuario(3L, TipoUsuario.EMPRESA);
		AutorizacaoOficina autorizacao = criarAutorizacao("K7M4P2XR", veiculo, proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(primeiraEmpresa, segundaEmpresa);
		when(autorizacaoOficinaRepository.findByCodigoIdentificador(autorizacao.getCodigoIdentificador()))
				.thenReturn(Optional.of(autorizacao));
		prepararProprietarioAtual(veiculo, proprietario);

		assertEquals(veiculo, service.validarEObterVeiculo("K7M4P2XR"));
		assertEquals(veiculo, service.validarEObterVeiculo("K7M4P2XR"));

		assertNull(autorizacao.getDataUtilizacao());
		assertNull(autorizacao.getEmpresaUtilizadora());
		verify(autorizacaoOficinaRepository, never()).save(any());
	}

	@Test
	void deveRejeitarUsuarioInativoAntesDeConsultarAutorizacao() {
		when(usuarioAutenticadoService.getUsuario()).thenThrow(new UsuarioNaoAutenticadoException());

		assertThrows(UsuarioNaoAutenticadoException.class,
				() -> service.validarEObterVeiculo("K7M4P2XR"));
		verify(autorizacaoOficinaRepository, never()).findByCodigoIdentificador(any());
	}

	@Test
	void deveInvalidarCodigoAposTransferencia() {
		Veiculo veiculo = criarVeiculo();
		Usuario antigoProprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario novoProprietario = criarUsuario(3L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		AutorizacaoOficina autorizacao = criarAutorizacao("K7M4P2XR", veiculo, antigoProprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
		when(autorizacaoOficinaRepository.findByCodigoIdentificador(autorizacao.getCodigoIdentificador()))
				.thenReturn(Optional.of(autorizacao));
		prepararProprietarioAtual(veiculo, novoProprietario);

		assertThrows(CodigoAutorizacaoInvalidoException.class, () -> service.validar("K7M4P2XR"));
	}

	@Test
	void deveRejeitarCodigoExpiradoUtilizadoOuRevogadoComMesmaMensagem() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);

		AutorizacaoOficina expirada = criarAutorizacao("K7M4P2XR", veiculo, proprietario);
		expirada.setDataExpiracao(LocalDateTime.now().minusMinutes(1));
		AutorizacaoOficina utilizada = criarAutorizacao("R7M4P2XK", veiculo, proprietario);
		utilizada.setDataUtilizacao(LocalDateTime.now());
		AutorizacaoOficina revogada = criarAutorizacao("M7K4P2XR", veiculo, proprietario);
		revogada.setDataRevogacao(LocalDateTime.now());

		for (AutorizacaoOficina autorizacao : List.of(expirada, utilizada, revogada)) {
			when(autorizacaoOficinaRepository.findByCodigoIdentificador(autorizacao.getCodigoIdentificador()))
					.thenReturn(Optional.of(autorizacao));
			CodigoAutorizacaoInvalidoException exception = assertThrows(
					CodigoAutorizacaoInvalidoException.class,
					() -> service.validar(codigoDaAutorizacao(autorizacao, expirada, utilizada)));
			assertEquals(CodigoAutorizacaoInvalidoException.MENSAGEM, exception.getMessage());
		}
	}

	@Test
	void deveBloquearVeiculoEAutorizacaoAntesDoConsumoEPermitirApenasUmUso() {
		Veiculo veiculo = criarVeiculo();
		Usuario proprietario = criarUsuario(1L, TipoUsuario.PROPRIETARIO);
		Usuario usuarioEmpresa = criarUsuario(2L, TipoUsuario.EMPRESA);
		Empresa empresa = new Empresa();
		empresa.setId(8L);
		AutorizacaoOficina autorizacao = criarAutorizacao("K7M4P2XR", veiculo, proprietario);
		when(autorizacaoOficinaRepository
				.findCandidataByCodigoIdentificador(autorizacao.getCodigoIdentificador()))
				.thenReturn(Optional.of(criarCandidata(autorizacao)));
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(autorizacaoOficinaRepository.findByIdParaAtualizacao(autorizacao.getId()))
				.thenReturn(Optional.of(autorizacao));
		prepararProprietarioAtual(veiculo, proprietario);

		AutorizacaoOficinaService.PreparacaoConsumo preparacao = service.prepararConsumo(
				"K7M4P2XR", usuarioEmpresa);
		service.marcarUtilizada(preparacao.autorizacao(), empresa);

		assertEquals(veiculo, preparacao.veiculo());
		assertEquals(empresa, autorizacao.getEmpresaUtilizadora());
		assertTrue(autorizacao.getDataUtilizacao() != null);
		verify(veiculoRepository).findByIdParaAtualizacao(veiculo.getId());
		verify(autorizacaoOficinaRepository).findByIdParaAtualizacao(autorizacao.getId());
		assertThrows(CodigoAutorizacaoInvalidoException.class,
				() -> service.prepararConsumo("K7M4P2XR", usuarioEmpresa));
	}

	private String codigoDaAutorizacao(
			AutorizacaoOficina autorizacao,
			AutorizacaoOficina expirada,
			AutorizacaoOficina utilizada) {
		if (autorizacao == expirada) return "K7M4P2XR";
		if (autorizacao == utilizada) return "R7M4P2XK";
		return "M7K4P2XR";
	}

	private AutorizacaoOficina criarAutorizacao(String codigo, Veiculo veiculo, Usuario proprietario) {
		AutorizacaoOficina autorizacao = new AutorizacaoOficina();
		autorizacao.setId(70L);
		autorizacao.setVeiculo(veiculo);
		autorizacao.setProprietarioGerador(proprietario);
		autorizacao.setCodigoHash(passwordEncoder.encode(codigo));
		autorizacao.setCodigoIdentificador(identificadorCodigoAutorizacao.gerar(codigo));
		autorizacao.setDataCriacao(LocalDateTime.now());
		autorizacao.setDataExpiracao(LocalDateTime.now().plusMinutes(30));
		return autorizacao;
	}

	private AutorizacaoOficinaCandidata criarCandidata(AutorizacaoOficina autorizacao) {
		return new AutorizacaoOficinaCandidata() {
			@Override
			public Long getId() {
				return autorizacao.getId();
			}

			@Override
			public Long getVeiculoId() {
				return autorizacao.getVeiculo().getId();
			}

			@Override
			public String getCodigoHash() {
				return autorizacao.getCodigoHash();
			}

		};
	}

	private void prepararGeracao(Veiculo veiculo, Usuario proprietario) {
		prepararProprietarioAtual(veiculo, proprietario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(autorizacaoOficinaRepository
				.findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNullAndDataExpiracaoAfter(
						any(), any())).thenReturn(List.of());
	}

	private void prepararProprietarioAtual(Veiculo veiculo, Usuario proprietario) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setVeiculo(veiculo);
		propriedade.setUsuario(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
	}

	private Veiculo criarVeiculo() {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(10L);
		veiculo.setMarca("Volkswagen");
		veiculo.setModelo("Polo");
		veiculo.setPlaca("ABC1D23");
		veiculo.setAno(2022);
		veiculo.setTipoCombustivel(TipoCombustivel.FLEX);
		return veiculo;
	}

	private Usuario criarUsuario(Long id, TipoUsuario tipo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(tipo);
		return usuario;
	}
}
