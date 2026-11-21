package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;

@Service
public class NotificacaoReservaService {

	private static final List<EventoNotificacao> EVENTOS_AGRUPAVEIS = Arrays.stream(
			EventoNotificacao.values())
			.filter(EventoNotificacao::isAgrupavel)
			.toList();

	private final NotificacaoRepository notificacaoRepository;
	private final UsuarioRepository usuarioRepository;
	private final AgrupadorNotificacoes agrupadorNotificacoes;
	private final Clock clock;
	private final long agrupamentoSegundos;
	private final int maxAlertasPorLote;
	private final int maxAlertasTelegramPorLote;
	private final int tamanhoMaximoMensagemTelegram;
	private final FormatadorMensagemTelegram formatadorTelegram;

	public NotificacaoReservaService(
			NotificacaoRepository notificacaoRepository,
			UsuarioRepository usuarioRepository,
			AgrupadorNotificacoes agrupadorNotificacoes,
			FormatadorMensagemTelegram formatadorTelegram,
			Clock clock,
			@Value("${mantensy.notificacoes.agrupamento-segundos:5}") long agrupamentoSegundos,
			@Value("${mantensy.notificacoes.max-alertas-por-lote:50}") int maxAlertasPorLote,
			@Value("${mantensy.telegram.max-alertas-por-lote:8}") int maxAlertasTelegramPorLote,
			@Value("${mantensy.telegram.max-message-characters:3800}") int tamanhoMaximoMensagemTelegram) {
		if (agrupamentoSegundos < 0 || maxAlertasPorLote <= 0
				|| maxAlertasTelegramPorLote <= 0 || tamanhoMaximoMensagemTelegram <= 0) {
			throw new IllegalStateException("As configurações de agrupamento são inválidas.");
		}
		this.notificacaoRepository = notificacaoRepository;
		this.usuarioRepository = usuarioRepository;
		this.agrupadorNotificacoes = agrupadorNotificacoes;
		this.formatadorTelegram = formatadorTelegram;
		this.clock = clock;
		this.agrupamentoSegundos = agrupamentoSegundos;
		this.maxAlertasPorLote = maxAlertasPorLote;
		this.maxAlertasTelegramPorLote = maxAlertasTelegramPorLote;
		this.tamanhoMaximoMensagemTelegram = tamanhoMaximoMensagemTelegram;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Optional<LoteNotificacao> reservarProximoLote() {
		LocalDateTime agora = LocalDateTime.now(clock);
		LocalDateTime limiteAgrupamento = agora.minusSeconds(agrupamentoSegundos);
		List<Notificacao> candidatas = notificacaoRepository.findPrimeiraElegivelParaProcessamento(
				StatusNotificacao.PENDENTE,
				agora,
				limiteAgrupamento,
				EVENTOS_AGRUPAVEIS,
				PageRequest.of(0, 1));
		if (candidatas.isEmpty()) {
			return Optional.empty();
		}

		Long usuarioId = candidatas.getFirst().getUsuarioDestinatario().getId();
		usuarioRepository.findByIdParaAtualizacao(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Destinatário da notificação não encontrado."));
		List<Notificacao> primeirasDoUsuario = notificacaoRepository
				.findPrimeiraElegivelDoUsuarioParaProcessamento(
						StatusNotificacao.PENDENTE,
						agora,
						limiteAgrupamento,
						EVENTOS_AGRUPAVEIS,
						usuarioId,
						PageRequest.of(0, 1));
		if (primeirasDoUsuario.isEmpty()) {
			return Optional.empty();
		}

		Notificacao primeira = primeirasDoUsuario.getFirst();
		List<Notificacao> notificacoes = completarGrupo(primeira, agora, limiteAgrupamento);
		notificacoes.forEach(notificacao -> marcarComoProcessando(notificacao, agora));
		return Optional.of(agrupadorNotificacoes.criarLote(notificacoes));
	}

	private List<Notificacao> completarGrupo(
			Notificacao primeira,
			LocalDateTime agora,
			LocalDateTime limiteAgrupamento) {
		inicializarDadosParaProcessamento(primeira);
		int limiteDoCanal = primeira.getCanal() == CanalNotificacao.TELEGRAM
				? maxAlertasTelegramPorLote
				: maxAlertasPorLote;
		if (!primeira.getEvento().isAgrupavel() || limiteDoCanal == 1) {
			return List.of(primeira);
		}

		List<Notificacao> notificacoes = new ArrayList<>();
		notificacoes.add(primeira);
		List<Notificacao> complementares = notificacaoRepository
				.findAgrupaveisDoGrupoParaProcessamento(
						StatusNotificacao.PENDENTE,
						agora,
						limiteAgrupamento,
						EVENTOS_AGRUPAVEIS,
						primeira.getUsuarioDestinatario().getId(),
						primeira.getCanal(),
						primeira.getId(),
						PageRequest.of(0, limiteDoCanal - 1));
		complementares.forEach(this::inicializarDadosParaProcessamento);
		if (primeira.getCanal() == CanalNotificacao.TELEGRAM) {
			for (Notificacao complementar : complementares) {
				List<Notificacao> tentativa = new ArrayList<>(notificacoes);
				tentativa.add(complementar);
				if (formatadorTelegram.formatar(tentativa).length() > tamanhoMaximoMensagemTelegram) {
					break;
				}
				notificacoes.add(complementar);
			}
		}
		else {
			notificacoes.addAll(complementares);
		}
		return notificacoes;
	}

	private void marcarComoProcessando(Notificacao notificacao, LocalDateTime agora) {
		notificacao.setStatus(StatusNotificacao.PROCESSANDO);
		notificacao.setDataProcessamento(agora);
		notificacao.setDataUltimaTentativa(agora);
		notificacao.setDataProximaTentativa(null);
		notificacao.setTentativas(notificacao.getTentativas() + 1);
		notificacao.setUltimoErro(null);
	}

	private void inicializarDadosParaProcessamento(Notificacao notificacao) {
		notificacao.getUsuarioDestinatario().getNome();
		notificacao.getUsuarioDestinatario().getEmail();
		Alerta alerta = notificacao.getAlerta();
		if (alerta == null) {
			return;
		}
		ItemRegistro item = alerta.getItemOrigem();
		Veiculo veiculo = item.getRegistro().getVeiculo();
		alerta.getMotivo();
		item.getNomeItem();
		item.getQuilometragemLimite();
		item.getDataLimite();
		veiculo.getMarca();
		veiculo.getModelo();
		veiculo.getPlaca();
		veiculo.getQuilometragemAtual();
	}
}
