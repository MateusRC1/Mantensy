package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;

@Service
public class NotificacaoProcessamentoService {

	private static final int TAMANHO_MAXIMO_ERRO = 500;
	private static final String ERRO_PROCESSAMENTO_INTERROMPIDO =
			"Processamento anterior interrompido antes da conclusão.";

	private final NotificacaoRepository notificacaoRepository;
	private final CalculadoraRetryNotificacao calculadoraRetry;
	private final NotificacaoReservaService reservaService;
	private final Clock clock;
	private final int maxLotesPorExecucao;
	private final int maxTentativas;
	private final long timeoutProcessamentoMs;

	public NotificacaoProcessamentoService(
			NotificacaoRepository notificacaoRepository,
			CalculadoraRetryNotificacao calculadoraRetry,
			NotificacaoReservaService reservaService,
			Clock clock,
			@Value("${mantensy.notificacoes.worker.lote:10}") int maxLotesPorExecucao,
			@Value("${mantensy.notificacoes.worker.max-tentativas:5}") int maxTentativas,
			@Value("${mantensy.notificacoes.worker.timeout-processamento-ms:300000}")
			long timeoutProcessamentoMs) {
		if (maxLotesPorExecucao <= 0
				|| maxTentativas <= 0
				|| timeoutProcessamentoMs <= 0) {
			throw new IllegalStateException("As configurações do worker devem ser maiores que zero.");
		}
		this.notificacaoRepository = notificacaoRepository;
		this.calculadoraRetry = calculadoraRetry;
		this.reservaService = reservaService;
		this.clock = clock;
		this.maxLotesPorExecucao = maxLotesPorExecucao;
		this.maxTentativas = maxTentativas;
		this.timeoutProcessamentoMs = timeoutProcessamentoMs;
	}

	public List<LoteNotificacao> reservarLotes() {
		List<LoteNotificacao> lotes = new ArrayList<>();
		for (int indice = 0; indice < maxLotesPorExecucao; indice++) {
			var lote = reservaService.reservarProximoLote();
			if (lote.isEmpty()) {
				break;
			}
			lotes.add(lote.get());
		}
		return lotes;
	}

	@Transactional
	public void registrarSucesso(List<Long> notificacaoIds) {
		LocalDateTime agora = LocalDateTime.now(clock);
		buscarProcessando(notificacaoIds).forEach(notificacao -> {
			notificacao.setStatus(StatusNotificacao.ENVIADA);
			notificacao.setDataEnvio(agora);
			notificacao.setDataProximaTentativa(null);
			notificacao.setUltimoErro(null);
		});
	}

	@Transactional
	public void registrarFalhaTemporaria(List<Long> notificacaoIds, String erroSanitizado) {
		registrarFalhaTemporaria(notificacaoIds, erroSanitizado, null);
	}

	@Transactional
	public void registrarFalhaTemporaria(
			List<Long> notificacaoIds,
			String erroSanitizado,
			Duration retryAfter) {
		LocalDateTime agora = LocalDateTime.now(clock);
		buscarProcessando(notificacaoIds).forEach(notificacao -> {
			notificacao.setUltimoErro(sanitizarErro(erroSanitizado));
			if (notificacao.getTentativas() >= maxTentativas) {
				notificacao.setStatus(StatusNotificacao.FALHA);
				notificacao.setDataProximaTentativa(null);
			}
			else {
				notificacao.setStatus(StatusNotificacao.PENDENTE);
				Duration atraso = retryAfter != null && !retryAfter.isNegative() && !retryAfter.isZero()
						? retryAfter
						: calculadoraRetry.calcularAtraso(notificacao.getTentativas());
				notificacao.setDataProximaTentativa(agora.plus(atraso));
			}
		});
	}

	@Transactional
	public void registrarFalhaPermanente(List<Long> notificacaoIds, String erroSanitizado) {
		buscarProcessando(notificacaoIds).forEach(notificacao -> {
			notificacao.setStatus(StatusNotificacao.FALHA);
			notificacao.setDataProximaTentativa(null);
			notificacao.setUltimoErro(sanitizarErro(erroSanitizado));
		});
	}

	@Transactional
	public int recuperarProcessamentosInterrompidos() {
		LocalDateTime agora = LocalDateTime.now(clock);
		LocalDateTime limite = agora.minusNanos(timeoutProcessamentoMs * 1_000_000);
		return notificacaoRepository.recuperarProcessamentosInterrompidos(
				StatusNotificacao.PROCESSANDO,
				StatusNotificacao.PENDENTE,
				limite,
				agora,
				ERRO_PROCESSAMENTO_INTERROMPIDO);
	}

	private List<Notificacao> buscarProcessando(List<Long> notificacaoIds) {
		List<Long> idsDistintos = notificacaoIds.stream().distinct().toList();
		List<Notificacao> notificacoes = notificacaoRepository
				.findTodasPorIdParaAtualizacao(idsDistintos);
		if (notificacoes.size() != idsDistintos.size()) {
			throw new IllegalStateException("Uma ou mais notificações não foram encontradas.");
		}
		if (notificacoes.stream().anyMatch(
				notificacao -> notificacao.getStatus() != StatusNotificacao.PROCESSANDO)) {
			throw new IllegalStateException("Uma ou mais notificações não estão reservadas.");
		}
		return notificacoes;
	}

	private String sanitizarErro(String erro) {
		String texto = erro == null || erro.isBlank()
				? "Falha ao processar notificação."
				: erro.trim();
		return texto.length() <= TAMANHO_MAXIMO_ERRO
				? texto
				: texto.substring(0, TAMANHO_MAXIMO_ERRO);
	}
}
