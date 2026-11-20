package br.com.mantensy.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

@Component
@ConditionalOnProperty(prefix = "mantensy.mail", name = "enabled", havingValue = "true")
public class ProcessadorEmail implements ProcessadorNotificacao {

	private final TokenConfirmacaoEmailService tokenService;
	private final ServicoEmail servicoEmail;

	public ProcessadorEmail(TokenConfirmacaoEmailService tokenService, ServicoEmail servicoEmail) {
		this.tokenService = tokenService;
		this.servicoEmail = servicoEmail;
	}

	@Override
	public boolean suporta(CanalNotificacao canal) {
		return canal == CanalNotificacao.EMAIL;
	}

	@Override
	public void processar(Notificacao notificacao) {
		String destino = notificacao.getDestino();
		if (destino == null && notificacao.getEvento() == EventoNotificacao.CONFIRMACAO_CADASTRO) {
			destino = notificacao.getUsuarioDestinatario().getEmail();
		}

		if (notificacao.getEvento() == EventoNotificacao.CONFIRMACAO_CADASTRO) {
			TokenConfirmacaoEmailService.TokenGerado token = tokenService.gerarParaEnvioCadastro(
					notificacao.getUsuarioDestinatario().getId(),
					destino);
			servicoEmail.enviarConfirmacaoCadastro(
					destino,
					notificacao.getUsuarioDestinatario().getNome(),
					token.tokenPuro(),
					token.validadeHoras());
			return;
		}

		if (notificacao.getEvento() == EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL) {
			TokenConfirmacaoEmailService.TokenGerado token = tokenService.gerarParaEnvioAlteracaoEmail(
					notificacao.getUsuarioDestinatario().getId(),
					destino);
			servicoEmail.enviarConfirmacaoAlteracaoEmail(
					destino,
					notificacao.getUsuarioDestinatario().getNome(),
					token.tokenPuro(),
					token.validadeHoras());
			return;
		}

		throw new FalhaPermanenteNotificacaoException("Evento de e-mail ainda não suportado.");
	}
}
