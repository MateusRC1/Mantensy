package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.dto.HistoricoManutencoesEmpresaResponse;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;

@ExtendWith(MockitoExtension.class)
class HistoricoManutencaoEmpresaServiceTests {

	@Mock
	private AutorizacaoOficinaService autorizacaoOficinaService;

	@Mock
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Mock
	private ItemRegistroRepository itemRegistroRepository;

	private HistoricoManutencaoEmpresaService service;

	@BeforeEach
	void configurar() {
		service = new HistoricoManutencaoEmpresaService(
				autorizacaoOficinaService,
				registroVeiculoRepository,
				itemRegistroRepository);
	}

	@Test
	void deveRetornarSomenteDadosPermitidosComItensCarregadosEmLote() {
		Veiculo veiculo = criarVeiculo(10L);
		RegistroVeiculo manutencao = criarRegistro(
				20L, veiculo, TipoRegistro.MANUTENCAO, LocalDateTime.of(2026, 11, 10, 19, 30), 72_500);
		RegistroVeiculo trocaOleo = criarRegistro(
				19L, veiculo, TipoRegistro.TROCA_OLEO, LocalDateTime.of(2026, 10, 5, 9, 0), 70_000);
		ItemRegistro pastilha = criarItem(30L, manutencao, "Pastilha de freio", 1.0, 250.0);
		ItemRegistro filtro = criarItem(31L, manutencao, "Filtro de ar", 2.0, 80.0);
		ItemRegistro oleo = criarItem(29L, trocaOleo, "Óleo 5W-30 Sintético", 4.0, 60.0);
		when(autorizacaoOficinaService.validarEObterVeiculo("K7M4P2XR")).thenReturn(veiculo);
		when(registroVeiculoRepository.findTop6ByVeiculoIdAndStatusAndTipoInOrderByDataDescIdDesc(
				veiculo.getId(), StatusRegistroVeiculo.APROVADO, java.util.Set.of(
						TipoRegistro.MANUTENCAO, TipoRegistro.TROCA_OLEO)))
				.thenReturn(List.of(manutencao, trocaOleo));
		when(itemRegistroRepository.findByRegistroIdInOrderByRegistroIdAscIdAsc(List.of(20L, 19L)))
				.thenReturn(List.of(oleo, pastilha, filtro));

		HistoricoManutencoesEmpresaResponse response = service.consultar("K7M4P2XR");

		assertEquals(2, response.registros().size());
		assertEquals(LocalDateTime.of(2026, 11, 10, 19, 30), response.registros().getFirst().data());
		assertEquals(72_500, response.registros().getFirst().quilometragem());
		assertEquals(TipoRegistro.MANUTENCAO, response.registros().getFirst().tipo());
		assertEquals(List.of("Pastilha de freio", "Filtro de ar"), response.registros().getFirst().itens()
				.stream().map(item -> item.nomeItem()).toList());
		assertEquals(List.of(1.0, 2.0), response.registros().getFirst().itens()
				.stream().map(item -> item.quantidade()).toList());
		assertEquals("Óleo 5W-30 Sintético", response.registros().get(1).itens().getFirst().nomeItem());
		verify(itemRegistroRepository).findByRegistroIdInOrderByRegistroIdAscIdAsc(List.of(20L, 19L));
	}

	@Test
	void deveRetornarListaVaziaSemConsultarItens() {
		Veiculo veiculo = criarVeiculo(10L);
		when(autorizacaoOficinaService.validarEObterVeiculo("K7M4P2XR")).thenReturn(veiculo);
		when(registroVeiculoRepository.findTop6ByVeiculoIdAndStatusAndTipoInOrderByDataDescIdDesc(
				org.mockito.ArgumentMatchers.eq(veiculo.getId()),
				org.mockito.ArgumentMatchers.eq(StatusRegistroVeiculo.APROVADO),
				anyCollection())).thenReturn(List.of());

		HistoricoManutencoesEmpresaResponse response = service.consultar("K7M4P2XR");

		assertTrue(response.registros().isEmpty());
		verify(itemRegistroRepository, never()).findByRegistroIdInOrderByRegistroIdAscIdAsc(anyList());
	}

	private Veiculo criarVeiculo(Long id) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		return veiculo;
	}

	private RegistroVeiculo criarRegistro(
			Long id,
			Veiculo veiculo,
			TipoRegistro tipo,
			LocalDateTime data,
			Integer quilometragem) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setId(id);
		registro.setVeiculo(veiculo);
		registro.setTipo(tipo);
		registro.setData(data);
		registro.setQuilometragem(quilometragem);
		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		return registro;
	}

	private ItemRegistro criarItem(
			Long id,
			RegistroVeiculo registro,
			String nome,
			Double quantidade,
			Double valorUnitario) {
		ItemRegistro item = new ItemRegistro();
		item.setId(id);
		item.setRegistro(registro);
		item.setNomeItem(nome);
		item.setQuantidade(quantidade);
		item.setValorUnitario(valorUnitario);
		return item;
	}
}
