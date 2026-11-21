package br.com.mantensy.service;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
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
	public void processar(LoteNotificacao lote) {
		if (lote.isAgrupavel()) {
			processarAlertas(lote);
			return;
		}
		if (lote.notificacoes().size() != 1) {
			throw new FalhaPermanenteNotificacaoException(
					"Evento individual recebido em lote com múltiplas notificações.");
		}
		Notificacao notificacao = lote.notificacoes().getFirst();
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

	private void processarAlertas(LoteNotificacao lote) {
		Usuario usuario = lote.usuarioDestinatario();
		if (!Boolean.TRUE.equals(usuario.getAtivo())) {
			throw new FalhaPermanenteNotificacaoException("Destinatário inativo.");
		}
		if (!usuario.isEmailEfetivamenteVerificado()) {
			throw new FalhaPermanenteNotificacaoException("E-mail do destinatário não confirmado.");
		}
		List<DadosEmailAlerta> dados = lote.notificacoes().stream()
				.map(this::converterAlerta)
				.toList();
		servicoEmail.enviarResumoAlertas(usuario.getEmail(), usuario.getNome(), dados);
	}

	private DadosEmailAlerta converterAlerta(Notificacao notificacao) {
		if (!notificacao.getEvento().isAgrupavel()) {
			throw new FalhaPermanenteNotificacaoException(
					"Evento individual presente em lote de alertas.");
		}
		Alerta alerta = notificacao.getAlerta();
		if (alerta == null) {
			throw new FalhaPermanenteNotificacaoException("Notificação de alerta sem alerta associado.");
		}

		ItemRegistro item = alerta.getItemOrigem();
		Veiculo veiculo = item.getRegistro().getVeiculo();
		return new DadosEmailAlerta(
				notificacao.getId(),
				notificacao.getDataCriacao(),
				notificacao.getEvento(),
				veiculo.getId(),
				veiculo.getMarca(),
				veiculo.getModelo(),
				veiculo.getPlaca(),
				item.getNomeItem(),
				alerta.getMotivo(),
				item.getQuilometragemLimite(),
				veiculo.getQuilometragemAtual(),
				item.getDataLimite());
	}
}
