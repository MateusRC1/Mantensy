package br.com.mantensy.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;

@Service
public class NotificacaoProcessamentoService {

	private static final int TAMANHO_MAXIMO_ERRO = 500;
	private static final String ERRO_PROCESSAMENTO_INTERROMPIDO =
			"Processamento anterior interrompido antes da conclusão.";

	private final NotificacaoRepository notificacaoRepository;
	private final CalculadoraRetryNotificacao calculadoraRetry;
	private final Clock clock;
	private final int tamanhoLote;
	private final int maxTentativas;
	private final long timeoutProcessamentoMs;

	public NotificacaoProcessamentoService(
			NotificacaoRepository notificacaoRepository,
			CalculadoraRetryNotificacao calculadoraRetry,
			Clock clock,
			@Value("${mantensy.notificacoes.worker.lote:10}") int tamanhoLote,
			@Value("${mantensy.notificacoes.worker.max-tentativas:5}") int maxTentativas,
			@Value("${mantensy.notificacoes.worker.timeout-processamento-ms:300000}")
			long timeoutProcessamentoMs) {
		if (tamanhoLote <= 0 || maxTentativas <= 0 || timeoutProcessamentoMs <= 0) {
			throw new IllegalStateException("As configurações do worker devem ser maiores que zero.");
		}
		this.notificacaoRepository = notificacaoRepository;
		this.calculadoraRetry = calculadoraRetry;
		this.clock = clock;
		this.tamanhoLote = tamanhoLote;
		this.maxTentativas = maxTentativas;
		this.timeoutProcessamentoMs = timeoutProcessamentoMs;
	}

	@Transactional
	public List<Notificacao> reservarLote() {
		LocalDateTime agora = LocalDateTime.now(clock);
		List<Notificacao> notificacoes = notificacaoRepository.findProntasParaProcessamento(
				StatusNotificacao.PENDENTE,
				agora,
				PageRequest.of(0, tamanhoLote));

		notificacoes.forEach(notificacao -> {
			inicializarDadosDoAlerta(notificacao);
			notificacao.setStatus(StatusNotificacao.PROCESSANDO);
			notificacao.setDataProcessamento(agora);
			notificacao.setDataUltimaTentativa(agora);
			notificacao.setDataProximaTentativa(null);
			notificacao.setTentativas(notificacao.getTentativas() + 1);
			notificacao.setUltimoErro(null);
		});

		return notificacoes;
	}

	private void inicializarDadosDoAlerta(Notificacao notificacao) {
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

	@Transactional
	public void registrarSucesso(Long notificacaoId) {
		Notificacao notificacao = buscarProcessando(notificacaoId);
		notificacao.setStatus(StatusNotificacao.ENVIADA);
		notificacao.setDataEnvio(LocalDateTime.now(clock));
		notificacao.setDataProximaTentativa(null);
		notificacao.setUltimoErro(null);
	}

	@Transactional
	public void registrarFalhaTemporaria(Long notificacaoId, String erroSanitizado) {
		Notificacao notificacao = buscarProcessando(notificacaoId);
		LocalDateTime agora = LocalDateTime.now(clock);
		notificacao.setUltimoErro(sanitizarErro(erroSanitizado));

		if (notificacao.getTentativas() >= maxTentativas) {
			notificacao.setStatus(StatusNotificacao.FALHA);
			notificacao.setDataProximaTentativa(null);
			return;
		}

		notificacao.setStatus(StatusNotificacao.PENDENTE);
		notificacao.setDataProximaTentativa(
				agora.plus(calculadoraRetry.calcularAtraso(notificacao.getTentativas())));
	}

	@Transactional
	public void registrarFalhaPermanente(Long notificacaoId, String erroSanitizado) {
		Notificacao notificacao = buscarProcessando(notificacaoId);
		notificacao.setStatus(StatusNotificacao.FALHA);
		notificacao.setDataProximaTentativa(null);
		notificacao.setUltimoErro(sanitizarErro(erroSanitizado));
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

	private Notificacao buscarProcessando(Long notificacaoId) {
		Notificacao notificacao = notificacaoRepository.findByIdParaAtualizacao(notificacaoId)
				.orElseThrow(() -> new IllegalStateException("Notificação não encontrada."));
		if (notificacao.getStatus() != StatusNotificacao.PROCESSANDO) {
			throw new IllegalStateException("A notificação não está reservada para processamento.");
		}
		return notificacao;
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
