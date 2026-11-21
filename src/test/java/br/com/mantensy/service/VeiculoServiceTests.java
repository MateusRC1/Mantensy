package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.dto.VeiculoAtualizacaoRequest;
import br.com.mantensy.dto.VeiculoCadastroRequest;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.TipoCombustivel;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.AnoVeiculoInvalidoException;
import br.com.mantensy.exception.PlacaInvalidaException;
import br.com.mantensy.exception.PlacaJaCadastradaException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class VeiculoServiceTests {

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private RegistroQuilometragemService registroQuilometragemService;

	private VeiculoService veiculoService;

	@BeforeEach
	void configurar() {
		veiculoService = new VeiculoService(
				veiculoRepository,
				propriedadeVeiculoRepository,
				registroQuilometragemService,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository));
	}

	@Test
	void deveCriarHistoricoInicialAoCadastrarVeiculo() {
		Usuario proprietario = new Usuario();
		proprietario.setId(1L);
		proprietario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		VeiculoCadastroRequest request = criarRequest();

		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.existsByPlaca("ABC1D23")).thenReturn(false);
		when(veiculoRepository.save(any(Veiculo.class))).thenAnswer(invocacao -> {
			Veiculo veiculo = invocacao.getArgument(0);
			veiculo.setId(10L);
			return veiculo;
		});

		veiculoService.cadastrar(request);

		ArgumentCaptor<Veiculo> veiculoCaptor = ArgumentCaptor.forClass(Veiculo.class);
		verify(registroQuilometragemService).registrarInicial(veiculoCaptor.capture());
		assertEquals(10L, veiculoCaptor.getValue().getId());
		assertEquals(12345, veiculoCaptor.getValue().getQuilometragemAtual());
		assertEquals(TipoCombustivel.FLEX, veiculoCaptor.getValue().getTipoCombustivel());

		ArgumentCaptor<PropriedadeVeiculo> propriedadeCaptor = ArgumentCaptor.forClass(PropriedadeVeiculo.class);
		verify(propriedadeVeiculoRepository).save(propriedadeCaptor.capture());
		assertEquals(proprietario, propriedadeCaptor.getValue().getUsuario());
		assertEquals(veiculoCaptor.getValue(), propriedadeCaptor.getValue().getVeiculo());
	}

	@ParameterizedTest
	@EnumSource(TipoCombustivel.class)
	void deveCadastrarERetornarCadaTipoCombustivel(TipoCombustivel tipoCombustivel) {
		Usuario proprietario = criarProprietario(1L);
		VeiculoCadastroRequest request = criarRequest();
		request.setTipoCombustivel(tipoCombustivel);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.save(any(Veiculo.class))).thenAnswer(invocacao -> {
			Veiculo veiculo = invocacao.getArgument(0);
			veiculo.setId(10L);
			return veiculo;
		});

		var response = veiculoService.cadastrar(request);

		assertEquals(tipoCombustivel, response.getTipoCombustivel());
		ArgumentCaptor<Veiculo> veiculoCaptor = ArgumentCaptor.forClass(Veiculo.class);
		verify(veiculoRepository).save(veiculoCaptor.capture());
		assertEquals(tipoCombustivel, veiculoCaptor.getValue().getTipoCombustivel());
	}

	@Test
	void deveListarSomenteVeiculosAtuaisDoUsuarioAutenticado() {
		Usuario proprietario = new Usuario();
		proprietario.setId(1L);

		Veiculo veiculo = new Veiculo();
		veiculo.setId(10L);
		veiculo.setPlaca("ABC1D23");
		veiculo.setMarca("Honda");
		veiculo.setModelo("Civic");
		veiculo.setAno(2022);
		veiculo.setQuilometragemAtual(12345);

		PropriedadeVeiculo propriedadeAtual = new PropriedadeVeiculo();
		propriedadeAtual.setUsuario(proprietario);
		propriedadeAtual.setVeiculo(veiculo);

		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(1L))
				.thenReturn(List.of(propriedadeAtual));

		var resposta = veiculoService.listarMeus();

		assertEquals(1, resposta.size());
		assertEquals(10L, resposta.getFirst().getId());
		assertEquals(1L, resposta.getFirst().getProprietarioId());
		verify(propriedadeVeiculoRepository).findByUsuarioIdAndDataFimIsNull(1L);
	}

	@Test
	void devePermitirProprietarioAtualConsultarVeiculo() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(proprietario, veiculo);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedadeAtual));

		var response = veiculoService.buscarPorId(veiculo.getId());

		assertEquals(veiculo.getId(), response.getId());
		assertEquals(proprietario.getId(), response.getProprietarioId());
		assertFalse(response.isPossuiFoto());
	}

	@Test
	void deveInformarSomenteAExistenciaDaFotoNoResponse() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		veiculo.setFotoArquivo("00000000-0000-0000-0000-000000000001.jpg");
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietario, veiculo)));

		var response = veiculoService.buscarPorId(veiculo.getId());

		assertTrue(response.isPossuiFoto());
	}

	@Test
	void deveNegarConsultaAoVeiculoDeOutroProprietario() {
		Usuario usuarioAutenticado = criarProprietario(1L);
		Usuario proprietarioAtual = criarProprietario(2L);
		Veiculo veiculo = criarVeiculo(10L);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioAutenticado);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, veiculo)));

		assertThrows(AcessoNegadoException.class, () -> veiculoService.buscarPorId(veiculo.getId()));
	}

	@Test
	void deveAtualizarSomenteDadosCadastraisDaMesmaEntidade() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		Integer quilometragemAnterior = veiculo.getQuilometragemAtual();
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		prepararAtualizacao(veiculo, proprietario);
		when(veiculoRepository.save(veiculo)).thenReturn(veiculo);

		var response = veiculoService.atualizar(veiculo.getId(), request);

		assertEquals(10L, response.getId());
		assertEquals("Toyota", response.getMarca());
		assertEquals("Corolla", response.getModelo());
		assertEquals("DEF2G34", response.getPlaca());
		assertEquals(2024, response.getAno());
		assertEquals(TipoCombustivel.DIESEL, response.getTipoCombustivel());
		assertEquals(quilometragemAnterior, response.getQuilometragemAtual());
		verify(veiculoRepository).findByIdParaAtualizacao(veiculo.getId());
		verify(veiculoRepository).existsByPlacaAndIdNot("DEF2G34", veiculo.getId());
		verify(veiculoRepository).save(veiculo);
		verify(registroQuilometragemService, never()).registrarInicial(any());
	}

	@Test
	void devePermitirManterMesmaPlaca() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		request.setPlaca("abc-1d23");
		prepararAtualizacao(veiculo, proprietario);
		when(veiculoRepository.save(veiculo)).thenReturn(veiculo);

		var response = veiculoService.atualizar(veiculo.getId(), request);

		assertEquals("ABC1D23", response.getPlaca());
		verify(veiculoRepository).existsByPlacaAndIdNot("ABC1D23", veiculo.getId());
	}

	@Test
	void devePermitirRemoverAno() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		request.setAno(null);
		prepararAtualizacao(veiculo, proprietario);
		when(veiculoRepository.save(veiculo)).thenReturn(veiculo);

		var response = veiculoService.atualizar(veiculo.getId(), request);

		assertNull(response.getAno());
	}

	@Test
	void devePermitirAtualizarCombustivelDeVeiculoAntigo() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		veiculo.setTipoCombustivel(null);
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		request.setTipoCombustivel(TipoCombustivel.FLEX);
		prepararAtualizacao(veiculo, proprietario);
		when(veiculoRepository.save(veiculo)).thenReturn(veiculo);

		var response = veiculoService.atualizar(veiculo.getId(), request);

		assertEquals(TipoCombustivel.FLEX, response.getTipoCombustivel());
	}

	@Test
	void deveConsultarVeiculoAntigoSemTipoCombustivel() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		veiculo.setTipoCombustivel(null);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietario, veiculo)));

		var response = veiculoService.buscarPorId(veiculo.getId());

		assertNull(response.getTipoCombustivel());
	}

	@Test
	void deveRejeitarPlacaPertencenteAOutroVeiculo() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		prepararAtualizacao(veiculo, proprietario);
		when(veiculoRepository.existsByPlacaAndIdNot("DEF2G34", veiculo.getId())).thenReturn(true);

		assertThrows(
				PlacaJaCadastradaException.class,
				() -> veiculoService.atualizar(veiculo.getId(), request));
		verify(veiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarPlacaInvalidaMesmoEmChamadaDiretaAoService() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		request.setPlaca("DEF/2G34");
		prepararAtualizacao(veiculo, proprietario);

		assertThrows(
				PlacaInvalidaException.class,
				() -> veiculoService.atualizar(veiculo.getId(), request));
		verify(veiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarAnoForaDoIntervaloMesmoEmChamadaDiretaAoService() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		VeiculoAtualizacaoRequest request = criarAtualizacaoRequest();
		request.setAno(1885);
		prepararAtualizacao(veiculo, proprietario);

		assertThrows(
				AnoVeiculoInvalidoException.class,
				() -> veiculoService.atualizar(veiculo.getId(), request));
		verify(veiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarAtualizacaoDeVeiculoInexistente() {
		Usuario proprietario = criarProprietario(1L);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.findByIdParaAtualizacao(99L)).thenReturn(Optional.empty());

		assertThrows(
				VeiculoNaoEncontradoException.class,
				() -> veiculoService.atualizar(99L, criarAtualizacaoRequest()));
	}

	@Test
	void deveRejeitarAtualizacaoPorOutroProprietario() {
		Usuario usuarioAutenticado = criarProprietario(1L);
		Usuario proprietarioAtual = criarProprietario(2L);
		Veiculo veiculo = criarVeiculo(10L);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioAutenticado);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, veiculo)));

		assertThrows(
				AcessoNegadoException.class,
				() -> veiculoService.atualizar(veiculo.getId(), criarAtualizacaoRequest()));
		verify(veiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarAtualizacaoPeloAntigoProprietario() {
		Usuario antigoProprietario = criarProprietario(1L);
		Usuario proprietarioAtual = criarProprietario(2L);
		Veiculo veiculo = criarVeiculo(10L);
		PropriedadeVeiculo propriedadeAntiga = criarPropriedade(antigoProprietario, veiculo);
		propriedadeAntiga.setDataFim(java.time.LocalDateTime.now().minusDays(1));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(antigoProprietario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, veiculo)));

		assertThrows(
				AcessoNegadoException.class,
				() -> veiculoService.atualizar(veiculo.getId(), criarAtualizacaoRequest()));
	}

	@Test
	void deveRejeitarAtualizacaoPorEmpresa() {
		Usuario empresa = new Usuario();
		empresa.setId(1L);
		empresa.setTipoUsuario(TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(empresa);

		assertThrows(
				AcessoNegadoException.class,
				() -> veiculoService.atualizar(10L, criarAtualizacaoRequest()));
		verify(veiculoRepository, never()).findByIdParaAtualizacao(any());
	}

	@Test
	void deveRejeitarVeiculoSemPropriedadeAtual() {
		Usuario proprietario = criarProprietario(1L);
		Veiculo veiculo = criarVeiculo(10L);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.empty());

		assertThrows(
				AcessoNegadoException.class,
				() -> veiculoService.atualizar(veiculo.getId(), criarAtualizacaoRequest()));
		verify(veiculoRepository, never()).save(any());
	}

	private VeiculoCadastroRequest criarRequest() {
		VeiculoCadastroRequest request = new VeiculoCadastroRequest();
		request.setPlaca("abc-1d23");
		request.setMarca("Honda");
		request.setModelo("Civic");
		request.setAno(2022);
		request.setTipoCombustivel(TipoCombustivel.FLEX);
		request.setQuilometragemAtual(12345);
		return request;
	}

	private VeiculoAtualizacaoRequest criarAtualizacaoRequest() {
		VeiculoAtualizacaoRequest request = new VeiculoAtualizacaoRequest();
		request.setMarca(" Toyota ");
		request.setModelo(" Corolla ");
		request.setPlaca("def-2g34");
		request.setAno(2024);
		request.setTipoCombustivel(TipoCombustivel.DIESEL);
		return request;
	}

	private void prepararAtualizacao(Veiculo veiculo, Usuario proprietario) {
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietario, veiculo)));
	}

	private Usuario criarProprietario(Long id) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		return usuario;
	}

	private Veiculo criarVeiculo(Long id) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setPlaca("ABC1D23");
		veiculo.setMarca("Honda");
		veiculo.setModelo("Civic");
		veiculo.setAno(2022);
		veiculo.setTipoCombustivel(TipoCombustivel.GASOLINA);
		veiculo.setQuilometragemAtual(12345);
		return veiculo;
	}

	private PropriedadeVeiculo criarPropriedade(Usuario usuario, Veiculo veiculo) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		return propriedade;
	}
}
