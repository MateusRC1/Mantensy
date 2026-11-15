package br.com.mantensy.service;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.HistoricoManutencoesEmpresaResponse;
import br.com.mantensy.dto.ItemHistoricoManutencaoEmpresaResponse;
import br.com.mantensy.dto.RegistroHistoricoManutencaoEmpresaResponse;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;

@Service
public class HistoricoManutencaoEmpresaService {

	private static final EnumSet<TipoRegistro> TIPOS_PERMITIDOS = EnumSet.of(
			TipoRegistro.MANUTENCAO,
			TipoRegistro.TROCA_OLEO);

	private final AutorizacaoOficinaService autorizacaoOficinaService;
	private final RegistroVeiculoRepository registroVeiculoRepository;
	private final ItemRegistroRepository itemRegistroRepository;

	public HistoricoManutencaoEmpresaService(
			AutorizacaoOficinaService autorizacaoOficinaService,
			RegistroVeiculoRepository registroVeiculoRepository,
			ItemRegistroRepository itemRegistroRepository) {
		this.autorizacaoOficinaService = autorizacaoOficinaService;
		this.registroVeiculoRepository = registroVeiculoRepository;
		this.itemRegistroRepository = itemRegistroRepository;
	}

	@Transactional(readOnly = true)
	public HistoricoManutencoesEmpresaResponse consultar(String codigo) {
		Veiculo veiculo = autorizacaoOficinaService.validarEObterVeiculo(codigo);
		List<RegistroVeiculo> registros = registroVeiculoRepository
				.findTop6ByVeiculoIdAndStatusAndTipoInOrderByDataDescIdDesc(
						veiculo.getId(),
						StatusRegistroVeiculo.APROVADO,
						TIPOS_PERMITIDOS);

		if (registros.isEmpty()) {
			return new HistoricoManutencoesEmpresaResponse(List.of());
		}

		List<Long> registroIds = registros.stream()
				.map(RegistroVeiculo::getId)
				.toList();
		Map<Long, List<ItemRegistro>> itensPorRegistro = itemRegistroRepository
				.findByRegistroIdInOrderByRegistroIdAscIdAsc(registroIds).stream()
				.collect(Collectors.groupingBy(item -> item.getRegistro().getId()));

		List<RegistroHistoricoManutencaoEmpresaResponse> respostas = registros.stream()
				.map(registro -> converterRegistro(
						registro,
						itensPorRegistro.getOrDefault(registro.getId(), List.of())))
				.toList();

		return new HistoricoManutencoesEmpresaResponse(respostas);
	}

	private RegistroHistoricoManutencaoEmpresaResponse converterRegistro(
			RegistroVeiculo registro,
			List<ItemRegistro> itens) {
		return new RegistroHistoricoManutencaoEmpresaResponse(
				registro.getData(),
				registro.getQuilometragem(),
				registro.getTipo(),
				itens.stream()
						.map(item -> new ItemHistoricoManutencaoEmpresaResponse(
								item.getNomeItem(),
								item.getQuantidade()))
						.toList());
	}
}
