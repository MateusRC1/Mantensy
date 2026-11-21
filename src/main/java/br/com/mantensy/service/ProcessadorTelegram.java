package br.com.mantensy.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.com.mantensy.entity.IntegracaoTelegram;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;
import br.com.mantensy.exception.FalhaTelegramException;
import br.com.mantensy.exception.FalhaTelegramException.Tipo;

@Component
public class ProcessadorTelegram implements ProcessadorNotificacao {

	private final TelegramClient telegramClient;
	private final IntegracaoTelegramService integracaoService;
	private final FormatadorMensagemTelegram formatador;
	private final int tamanhoMaximoMensagem;

	public ProcessadorTelegram(
			TelegramClient telegramClient,
			IntegracaoTelegramService integracaoService,
			FormatadorMensagemTelegram formatador,
			@Value("${mantensy.telegram.max-message-characters:3800}") int tamanhoMaximoMensagem) {
		if (tamanhoMaximoMensagem <= 0 || tamanhoMaximoMensagem > 4096) {
			throw new IllegalStateException("O limite da mensagem Telegram é inválido.");
		}
		this.telegramClient = telegramClient;
		this.integracaoService = integracaoService;
		this.formatador = formatador;
		this.tamanhoMaximoMensagem = tamanhoMaximoMensagem;
	}

	@Override
	public boolean suporta(CanalNotificacao canal) {
		return canal == CanalNotificacao.TELEGRAM;
	}

	@Override
	public void processar(LoteNotificacao lote) {
		if (!lote.isAgrupavel()) {
			throw new FalhaPermanenteNotificacaoException("Evento Telegram não suportado.");
		}
		Notificacao primeira = lote.notificacoes().getFirst();
		String destino = primeira.getDestino();
		if (destino == null || lote.notificacoes().stream()
				.anyMatch(notificacao -> !destino.equals(notificacao.getDestino()))) {
			throw new FalhaPermanenteNotificacaoException("Destino Telegram ausente ou inconsistente.");
		}
		IntegracaoTelegram integracao = integracaoService
				.buscarAtivaDoUsuario(lote.usuarioDestinatario().getId())
				.filter(atual -> destino.equals(atual.getChatId()))
				.orElseThrow(() -> new FalhaPermanenteNotificacaoException(
						"Integração Telegram não está mais ativa."));
		String mensagem = formatador.formatar(lote.notificacoes());
		if (mensagem.length() > tamanhoMaximoMensagem) {
			throw new FalhaPermanenteNotificacaoException("Mensagem Telegram excede o limite seguro.");
		}

		try {
			telegramClient.enviarMensagem(integracao.getChatId(), mensagem);
		}
		catch (FalhaTelegramException exception) {
			if (exception.getTipo() == Tipo.DESTINO_INVALIDO) {
				integracaoService.desativarDestinoInvalido(
						lote.usuarioDestinatario().getId(),
						destino);
				throw new FalhaPermanenteNotificacaoException("Destino Telegram deixou de ser válido.");
			}
			if (exception.getTipo() == Tipo.PERMANENTE) {
				throw new FalhaPermanenteNotificacaoException("Falha permanente no envio Telegram.");
			}
			throw exception;
		}
	}
}
