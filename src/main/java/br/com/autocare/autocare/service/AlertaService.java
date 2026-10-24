package br.com.autocare.autocare.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.AlertaResponse;
import br.com.autocare.autocare.entity.Alerta;
import br.com.autocare.autocare.entity.ItemRegistro;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.MotivoAlerta;
import br.com.autocare.autocare.enums.StatusAlerta;
import br.com.autocare.autocare.enums.StatusRegistroVeiculo;
import br.com.autocare.autocare.enums.TipoAlerta;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AlertaJaResolvidoException;
import br.com.autocare.autocare.exception.AlertaNaoEncontradoException;
import br.com.autocare.autocare.exception.AlertaNaoPertenceAoVeiculoException;
import br.com.autocare.autocare.exception.UsuarioNaoEhProprietarioException;
import br.com.autocare.autocare.exception.VeiculoNaoEncontradoException;
import br.com.autocare.autocare.repository.AlertaRepository;
import br.com.autocare.autocare.repository.ItemRegistroRepository;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@Service
public class AlertaService {

	private final AlertaRepository alertaRepository;
	private final ItemRegistroRepository itemRegistroRepository;
	private final VeiculoRepository veiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;
	private final int antecedenciaKm;
	private final int antecedenciaDias;

	public AlertaService(AlertaRepository alertaRepository,
			ItemRegistroRepository itemRegistroRepository,
			VeiculoRepository veiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService,
			@Value("${autocare.alertas.antecedencia-km}") int antecedenciaKm,
			@Value("${autocare.alertas.antecedencia-dias}") int antecedenciaDias) {
		this.alertaRepository = alertaRepository;
		this.itemRegistroRepository = itemRegistroRepository;
		this.veiculoRepository = veiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
		this.antecedenciaKm = antecedenciaKm;
		this.antecedenciaDias = antecedenciaDias;
	}

	@Transactional
	public void processarAlertasDoVeiculo(Long veiculoId) {
		Veiculo veiculo = buscarVeiculo(veiculoId);
		LocalDate dataAtual = LocalDate.now();

		itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculoId,
				StatusRegistroVeiculo.APROVADO)
				.forEach(item -> avaliarItem(item, veiculo.getQuilometragemAtual(), dataAtual));
	}

	@Transactional
	public List<AlertaResponse> listarAtivosPorVeiculo(Long veiculoId) {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, proprietario);
		processarAlertasDoVeiculo(veiculoId);

		return buscarAlertasAtivos(veiculoId).stream()
				.map(this::converterParaResponse)
				.toList();
	}

	@Transactional
	public List<AlertaResponse> listarMeus() {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new UsuarioNaoEhProprietarioException(proprietario.getId());
		}

		List<Long> veiculoIds = propriedadeVeiculoRepository
				.findByUsuarioIdAndDataFimIsNull(proprietario.getId()).stream()
				.map(propriedade -> propriedade.getVeiculo().getId())
				.distinct()
				.toList();

		veiculoIds.forEach(this::processarAlertasDoVeiculo);

		return veiculoIds.stream()
				.flatMap(veiculoId -> buscarAlertasAtivos(veiculoId).stream())
				.sorted(Comparator.comparing(Alerta::getDataGeracao).reversed())
				.map(this::converterParaResponse)
				.toList();
	}

	@Transactional
	public void resolverAlerta(Long alertaId, ItemRegistro itemResolucao, Veiculo veiculo) {
		Alerta alerta = buscarAlertaAtivoDoVeiculo(alertaId, veiculo);
		resolverAlerta(alerta, itemResolucao, veiculo);
	}

	public Alerta buscarAlertaAtivoDoVeiculo(Long alertaId, Veiculo veiculo) {
		Alerta alerta = alertaRepository.findById(alertaId)
				.orElseThrow(() -> new AlertaNaoEncontradoException(alertaId));
		validarAlertaAtivoDoVeiculo(alerta, veiculo);
		return alerta;
	}

	public void validarAlertaAtivoDoVeiculo(Alerta alerta, Veiculo veiculo) {

		if (alerta.getStatus() != StatusAlerta.ATIVO) {
			throw new AlertaJaResolvidoException(alerta.getId());
		}

		Long veiculoDoAlertaId = alerta.getItemOrigem().getRegistro().getVeiculo().getId();
		if (!veiculoDoAlertaId.equals(veiculo.getId())) {
			throw new AlertaNaoPertenceAoVeiculoException(alerta.getId(), veiculo.getId());
		}
	}

	@Transactional
	public void resolverAlerta(Alerta alerta, ItemRegistro itemResolucao, Veiculo veiculo) {
		validarAlertaAtivoDoVeiculo(alerta, veiculo);

		alerta.setStatus(StatusAlerta.RESOLVIDO);
		alerta.setDataResolucao(LocalDateTime.now());
		alerta.setItemResolucao(itemResolucao);
		alertaRepository.save(alerta);
	}

	private void avaliarItem(ItemRegistro item, Integer quilometragemAtual, LocalDate dataAtual) {
		if (item.getQuilometragemLimite() == null && item.getDataLimite() == null) {
			return;
		}

		if (alertaRepository.existsByItemOrigemIdAndStatus(item.getId(), StatusAlerta.RESOLVIDO)) {
			return;
		}

		Optional<AvaliacaoAlerta> avaliacao = avaliarLimites(item, quilometragemAtual, dataAtual);
		if (avaliacao.isEmpty()) {
			return;
		}

		Alerta alerta = alertaRepository
				.findByItemOrigemIdAndStatus(item.getId(), StatusAlerta.ATIVO)
				.orElseGet(() -> criarAlerta(item));
		AvaliacaoAlerta resultado = avaliacao.get();

		if (alerta.getId() == null
				|| alerta.getTipo() != resultado.tipo()
				|| alerta.getMotivo() != resultado.motivo()) {
			alerta.setTipo(resultado.tipo());
			alerta.setMotivo(resultado.motivo());
			alertaRepository.save(alerta);
		}
	}

	private Optional<AvaliacaoAlerta> avaliarLimites(
			ItemRegistro item,
			Integer quilometragemAtual,
			LocalDate dataAtual) {
		boolean quilometragemVencida = item.getQuilometragemLimite() != null
				&& quilometragemAtual >= item.getQuilometragemLimite();
		boolean tempoVencido = item.getDataLimite() != null
				&& !dataAtual.isBefore(item.getDataLimite());

		if (quilometragemVencida || tempoVencido) {
			return Optional.of(new AvaliacaoAlerta(
					TipoAlerta.MANUTENCAO_VENCIDA,
					determinarMotivo(quilometragemVencida, tempoVencido)));
		}

		boolean quilometragemProxima = item.getQuilometragemLimite() != null
				&& quilometragemAtual >= item.getQuilometragemLimite() - antecedenciaKm;
		boolean tempoProximo = item.getDataLimite() != null
				&& !dataAtual.isBefore(item.getDataLimite().minusDays(antecedenciaDias));

		if (quilometragemProxima || tempoProximo) {
			return Optional.of(new AvaliacaoAlerta(
					TipoAlerta.MANUTENCAO_PROXIMA,
					determinarMotivo(quilometragemProxima, tempoProximo)));
		}

		return Optional.empty();
	}

	private MotivoAlerta determinarMotivo(boolean porQuilometragem, boolean porTempo) {
		if (porQuilometragem && porTempo) {
			return MotivoAlerta.AMBOS;
		}

		return porQuilometragem ? MotivoAlerta.QUILOMETRAGEM : MotivoAlerta.TEMPO;
	}

	private Alerta criarAlerta(ItemRegistro item) {
		Alerta alerta = new Alerta();
		alerta.setItemOrigem(item);
		alerta.setItemResolucao(null);
		alerta.setStatus(StatusAlerta.ATIVO);
		alerta.setDataGeracao(LocalDateTime.now());
		alerta.setDataResolucao(null);
		return alerta;
	}

	private Veiculo buscarVeiculo(Long veiculoId) {
		return veiculoRepository.findById(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
	}

	private List<Alerta> buscarAlertasAtivos(Long veiculoId) {
		return alertaRepository.findByItemOrigemRegistroVeiculoIdAndStatusOrderByDataGeracaoDesc(
				veiculoId,
				StatusAlerta.ATIVO);
	}

	private AlertaResponse converterParaResponse(Alerta alerta) {
		ItemRegistro item = alerta.getItemOrigem();
		return new AlertaResponse(
				alerta.getId(),
				item.getRegistro().getVeiculo().getId(),
				item.getId(),
				item.getNomeItem(),
				alerta.getTipo(),
				alerta.getStatus(),
				alerta.getMotivo(),
				alerta.getDataGeracao(),
				item.getQuilometragemLimite(),
				item.getDataLimite());
	}

	private record AvaliacaoAlerta(TipoAlerta tipo, MotivoAlerta motivo) {
	}
}
