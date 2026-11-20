package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.AlertaResponse;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.enums.StatusAlerta;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoAlerta;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AlertaJaResolvidoException;
import br.com.mantensy.exception.AlertaNaoEncontradoException;
import br.com.mantensy.exception.AlertaNaoPertenceAoVeiculoException;
import br.com.mantensy.exception.UsuarioNaoEhProprietarioException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.ItemRegistroRepository.CandidatoProcessamentoTemporal;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@Service
public class AlertaService {

	private final AlertaRepository alertaRepository;
	private final ItemRegistroRepository itemRegistroRepository;
	private final VeiculoRepository veiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;
	private final NotificacaoService notificacaoService;
	private final Clock clock;
	private final int antecedenciaKm;
	private final int antecedenciaDias;
	private final int tamanhoLoteTemporal;

	public AlertaService(AlertaRepository alertaRepository,
			ItemRegistroRepository itemRegistroRepository,
			VeiculoRepository veiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService,
			NotificacaoService notificacaoService,
			Clock clock,
			@Value("${mantensy.alertas.antecedencia-km}") int antecedenciaKm,
			@Value("${mantensy.alertas.antecedencia-dias}") int antecedenciaDias,
			@Value("${mantensy.alertas.scheduler.lote:100}") int tamanhoLoteTemporal) {
		if (tamanhoLoteTemporal <= 0) {
			throw new IllegalStateException("O lote do processamento temporal deve ser maior que zero.");
		}
		this.alertaRepository = alertaRepository;
		this.itemRegistroRepository = itemRegistroRepository;
		this.veiculoRepository = veiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
		this.notificacaoService = notificacaoService;
		this.clock = clock;
		this.antecedenciaKm = antecedenciaKm;
		this.antecedenciaDias = antecedenciaDias;
		this.tamanhoLoteTemporal = tamanhoLoteTemporal;
	}

	@Transactional
	public void processarAlertasDoVeiculo(Long veiculoId) {
		Veiculo veiculo = buscarVeiculoParaAtualizacao(veiculoId);
		LocalDate dataAtual = LocalDate.now(clock);

		itemRegistroRepository.findByRegistroVeiculoIdAndRegistroStatus(
				veiculoId,
				StatusRegistroVeiculo.APROVADO)
				.forEach(item -> avaliarItemDoVeiculo(item, veiculo, dataAtual));
	}

	@Transactional
	public ResultadoProcessamentoTemporal processarAlertasTemporais() {
		LocalDate dataAtual = LocalDate.now(clock);
		LocalDate dataMaxima = dataAtual.plusDays(antecedenciaDias);
		long ultimoItemId = 0L;
		int itensAvaliados = 0;
		int eventosGerados = 0;
		List<CandidatoProcessamentoTemporal> candidatos;

		do {
			candidatos = itemRegistroRepository.findCandidatosProcessamentoTemporal(
					ultimoItemId,
					dataMaxima,
					StatusRegistroVeiculo.APROVADO,
					StatusAlerta.RESOLVIDO,
					StatusAlerta.ATIVO,
					TipoAlerta.MANUTENCAO_VENCIDA,
					PageRequest.of(0, tamanhoLoteTemporal));
			if (candidatos.isEmpty()) {
				break;
			}

			ultimoItemId = candidatos.get(candidatos.size() - 1).getItemId();
			Map<Long, Veiculo> veiculos = bloquearVeiculos(candidatos);
			List<Long> itemIds = candidatos.stream()
					.map(CandidatoProcessamentoTemporal::getItemId)
					.toList();
			Map<Long, ItemRegistro> itens = itemRegistroRepository
					.findByIdInComRegistroEVeiculo(itemIds).stream()
					.collect(Collectors.toMap(ItemRegistro::getId, Function.identity()));
			Map<Long, Alerta> alertas = alertaRepository.findByItemOrigemIdIn(itemIds).stream()
					.collect(Collectors.toMap(alerta -> alerta.getItemOrigem().getId(), Function.identity()));

			for (CandidatoProcessamentoTemporal candidato : candidatos) {
				ItemRegistro item = itens.get(candidato.getItemId());
				Veiculo veiculo = veiculos.get(candidato.getVeiculoId());
				if (item == null || veiculo == null) {
					continue;
				}
				itensAvaliados++;
				eventosGerados += avaliarItem(
						item,
						veiculo.getQuilometragemAtual(),
						dataAtual,
						Optional.ofNullable(alertas.get(item.getId())));
			}
		}
		while (candidatos.size() == tamanhoLoteTemporal);

		return new ResultadoProcessamentoTemporal(itensAvaliados, eventosGerados);
	}

	@Transactional(readOnly = true)
	public List<AlertaResponse> listarAtivosPorVeiculo(Long veiculoId) {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, proprietario);
		return buscarAlertasAtivos(veiculoId).stream()
				.map(this::converterParaResponse)
				.toList();
	}

	@Transactional(readOnly = true)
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
		alerta.setDataResolucao(LocalDateTime.now(clock));
		alerta.setItemResolucao(itemResolucao);
		alertaRepository.save(alerta);
	}

	private void avaliarItemDoVeiculo(ItemRegistro item, Veiculo veiculo, LocalDate dataAtual) {
		if (item.getQuilometragemLimite() == null && item.getDataLimite() == null) {
			return;
		}
		avaliarItem(
				item,
				veiculo.getQuilometragemAtual(),
				dataAtual,
				alertaRepository.findByItemOrigemId(item.getId()));
	}

	private int avaliarItem(
			ItemRegistro item,
			Integer quilometragemAtual,
			LocalDate dataAtual,
			Optional<Alerta> alertaExistente) {
		if (item.getQuilometragemLimite() == null && item.getDataLimite() == null) {
			return 0;
		}
		if (alertaExistente.isPresent()
				&& alertaExistente.get().getStatus() == StatusAlerta.RESOLVIDO) {
			return 0;
		}

		Optional<AvaliacaoAlerta> avaliacao = avaliarLimites(item, quilometragemAtual, dataAtual);
		if (avaliacao.isEmpty()) {
			return 0;
		}

		Alerta alerta = alertaExistente.orElseGet(() -> criarAlerta(item));
		AvaliacaoAlerta resultado = avaliacao.get();
		TipoAlerta tipoAnterior = alerta.getTipo();
		boolean alertaNovo = alerta.getId() == null;
		if (!alertaNovo
				&& tipoAnterior == TipoAlerta.MANUTENCAO_VENCIDA
				&& resultado.tipo() == TipoAlerta.MANUTENCAO_PROXIMA) {
			return 0;
		}

		EventoNotificacao evento = determinarEvento(alertaNovo, tipoAnterior, resultado.tipo());
		if (alertaNovo
				|| tipoAnterior != resultado.tipo()
				|| alerta.getMotivo() != resultado.motivo()) {
			alerta.setTipo(resultado.tipo());
			alerta.setMotivo(resultado.motivo());
			alerta = alertaRepository.saveAndFlush(alerta);
		}

		if (evento != null) {
			registrarNotificacao(alerta, evento);
			return 1;
		}
		return 0;
	}

	private EventoNotificacao determinarEvento(
			boolean alertaNovo,
			TipoAlerta tipoAnterior,
			TipoAlerta novoTipo) {
		if (alertaNovo) {
			return novoTipo == TipoAlerta.MANUTENCAO_PROXIMA
					? EventoNotificacao.ALERTA_PROXIMO
					: EventoNotificacao.ALERTA_VENCIDO;
		}
		if (tipoAnterior == TipoAlerta.MANUTENCAO_PROXIMA
				&& novoTipo == TipoAlerta.MANUTENCAO_VENCIDA) {
			return EventoNotificacao.ALERTA_VENCIDO;
		}
		return null;
	}

	private void registrarNotificacao(Alerta alerta, EventoNotificacao evento) {
		Long veiculoId = alerta.getItemOrigem().getRegistro().getVeiculo().getId();
		propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculoId)
				.map(propriedade -> propriedade.getUsuario())
				.filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
				.ifPresent(usuario -> notificacaoService.registrarAlerta(usuario, alerta, evento));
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
		alerta.setDataGeracao(LocalDateTime.now(clock));
		alerta.setDataResolucao(null);
		return alerta;
	}

	private Map<Long, Veiculo> bloquearVeiculos(List<CandidatoProcessamentoTemporal> candidatos) {
		return candidatos.stream()
				.map(CandidatoProcessamentoTemporal::getVeiculoId)
				.distinct()
				.sorted()
				.map(this::buscarVeiculoParaAtualizacao)
				.collect(Collectors.toMap(Veiculo::getId, Function.identity()));
	}

	private Veiculo buscarVeiculoParaAtualizacao(Long veiculoId) {
		return veiculoRepository.findByIdParaAtualizacao(veiculoId)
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

	public record ResultadoProcessamentoTemporal(int itensAvaliados, int eventosGerados) {
	}

	private record AvaliacaoAlerta(TipoAlerta tipo, MotivoAlerta motivo) {
	}
}
