package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import br.com.autocare.autocare.dto.AtualizacaoQuilometragemRequest;
import br.com.autocare.autocare.dto.RegistroQuilometragemResponse;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.RegistroQuilometragem;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.OrigemQuilometragem;
import br.com.autocare.autocare.enums.TipoRegistro;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.QuilometragemInvalidaException;
import br.com.autocare.autocare.exception.UsuarioNaoPodeRegistrarNoVeiculoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.RegistroQuilometragemRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class RegistroQuilometragemServiceTests {

	@Mock
	private RegistroQuilometragemRepository registroQuilometragemRepository;

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private AlertaService alertaService;

	private RegistroQuilometragemService registroQuilometragemService;

	@BeforeEach
	void configurar() {
		registroQuilometragemService = new RegistroQuilometragemService(
				registroQuilometragemRepository,
				veiculoRepository,
				propriedadeVeiculoRepository,
				alertaService,
				usuarioAutenticadoService);
	}

	@Test
	void deveAtualizarManualmenteERegistrarNoHistorico() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L);
		AtualizacaoQuilometragemRequest request = criarRequest(51000);
		prepararAtualizacaoManual(veiculo, proprietario);
		prepararPersistenciaDoHistorico();

		RegistroQuilometragemResponse response = registroQuilometragemService
				.atualizarManualmente(veiculo.getId(), request);

		assertEquals(51000, veiculo.getQuilometragemAtual());
		assertEquals(51000, response.getQuilometragem());
		assertEquals(OrigemQuilometragem.ATUALIZACAO_MANUAL, response.getOrigem());
		assertNotNull(response.getDataRegistro());
		verify(veiculoRepository).save(veiculo);
		verify(alertaService).processarAlertasDoVeiculo(veiculo.getId());
	}

	@Test
	void naoDeveCriarRegistroQuandoQuilometragemNaoMudar() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L);
		AtualizacaoQuilometragemRequest request = criarRequest(50000);
		RegistroQuilometragem registroAtual = criarRegistro(20L, veiculo, 50000,
				OrigemQuilometragem.ATUALIZACAO_MANUAL);
		prepararAtualizacaoManual(veiculo, proprietario);
		when(registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculo.getId()))
				.thenReturn(List.of(registroAtual));

		RegistroQuilometragemResponse response = registroQuilometragemService
				.atualizarManualmente(veiculo.getId(), request);

		assertEquals(registroAtual.getId(), response.getId());
		verify(veiculoRepository, never()).save(any());
		verify(registroQuilometragemRepository, never()).save(any());
		verify(alertaService, never()).processarAlertasDoVeiculo(any());
	}

	@Test
	void deveImpedirReducaoDaQuilometragem() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario proprietario = criarUsuario(1L);
		AtualizacaoQuilometragemRequest request = criarRequest(49000);
		prepararAtualizacaoManual(veiculo, proprietario);

		assertThrows(
				QuilometragemInvalidaException.class,
				() -> registroQuilometragemService.atualizarManualmente(veiculo.getId(), request));
		verify(veiculoRepository, never()).save(any());
		verify(registroQuilometragemRepository, never()).save(any());
		verify(alertaService, never()).processarAlertasDoVeiculo(any());
	}

	@Test
	void deveImpedirAtualizacaoPorUsuarioAutenticadoQueNaoEhProprietarioAtual() {
		Veiculo veiculo = criarVeiculo(10L, 50000);
		Usuario usuarioAutenticado = criarUsuario(1L);
		Usuario proprietarioAtual = criarUsuario(2L);
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setVeiculo(veiculo);
		propriedade.setUsuario(proprietarioAtual);
		AtualizacaoQuilometragemRequest request = criarRequest(51000);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioAutenticado);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));

		assertThrows(
				UsuarioNaoPodeRegistrarNoVeiculoException.class,
				() -> registroQuilometragemService.atualizarManualmente(veiculo.getId(), request));

		verify(veiculoRepository, never()).save(any());
		verify(registroQuilometragemRepository, never()).save(any());
	}

	@Test
	void deveMapearTipoDoRegistroParaOrigemDaQuilometragem() {
		Veiculo veiculo = criarVeiculo(10L, 1000);
		prepararPersistenciaDoHistorico();

		registroQuilometragemService.atualizarPorRegistro(veiculo, 1100, TipoRegistro.ABASTECIMENTO);
		registroQuilometragemService.atualizarPorRegistro(veiculo, 1200, TipoRegistro.TROCA_OLEO);
		registroQuilometragemService.atualizarPorRegistro(veiculo, 1300, TipoRegistro.MANUTENCAO);

		ArgumentCaptor<RegistroQuilometragem> captor = ArgumentCaptor.forClass(RegistroQuilometragem.class);
		verify(registroQuilometragemRepository, org.mockito.Mockito.times(3)).save(captor.capture());
		assertEquals(
				List.of(
						OrigemQuilometragem.ABASTECIMENTO,
						OrigemQuilometragem.TROCA_OLEO,
						OrigemQuilometragem.MANUTENCAO),
				captor.getAllValues().stream().map(RegistroQuilometragem::getOrigem).toList());
	}

	@Test
	void deveRegistrarQuilometragemInicialSemAlterarOVeiculo() {
		Veiculo veiculo = criarVeiculo(10L, 12345);
		prepararPersistenciaDoHistorico();

		registroQuilometragemService.registrarInicial(veiculo);

		ArgumentCaptor<RegistroQuilometragem> captor = ArgumentCaptor.forClass(RegistroQuilometragem.class);
		verify(registroQuilometragemRepository).save(captor.capture());
		assertEquals(12345, captor.getValue().getQuilometragem());
		assertEquals(OrigemQuilometragem.ATUALIZACAO_MANUAL, captor.getValue().getOrigem());
		verify(veiculoRepository, never()).save(any());
	}

	private void prepararAtualizacaoManual(Veiculo veiculo, Usuario proprietario) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setVeiculo(veiculo);
		propriedade.setUsuario(proprietario);

		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(proprietario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
	}

	private void prepararPersistenciaDoHistorico() {
		when(registroQuilometragemRepository.save(any(RegistroQuilometragem.class))).thenAnswer(invocacao -> {
			RegistroQuilometragem registro = invocacao.getArgument(0);
			registro.setId(20L);
			return registro;
		});
	}

	private AtualizacaoQuilometragemRequest criarRequest(Integer quilometragem) {
		AtualizacaoQuilometragemRequest request = new AtualizacaoQuilometragemRequest();
		request.setQuilometragem(quilometragem);
		return request;
	}

	private Veiculo criarVeiculo(Long id, Integer quilometragemAtual) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setQuilometragemAtual(quilometragemAtual);
		return veiculo;
	}

	private Usuario criarUsuario(Long id) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		return usuario;
	}

	private RegistroQuilometragem criarRegistro(
			Long id,
			Veiculo veiculo,
			Integer quilometragem,
			OrigemQuilometragem origem) {
		RegistroQuilometragem registro = new RegistroQuilometragem();
		registro.setId(id);
		registro.setVeiculo(veiculo);
		registro.setQuilometragem(quilometragem);
		registro.setDataRegistro(LocalDateTime.of(2026, 9, 27, 10, 0));
		registro.setOrigem(origem);
		return registro;
	}
}
