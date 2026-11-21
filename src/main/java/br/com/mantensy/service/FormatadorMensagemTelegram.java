package br.com.mantensy.service;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

@Component
public class FormatadorMensagemTelegram {

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final NumberFormat NUMERO = NumberFormat.getIntegerInstance(Locale.of("pt", "BR"));

	public String formatar(List<Notificacao> notificacoes) {
		if (notificacoes == null || notificacoes.isEmpty()) {
			throw new FalhaPermanenteNotificacaoException("Lote Telegram vazio.");
		}

		List<DadosAlertaTelegram> dados = notificacoes.stream()
				.map(this::converter)
				.sorted(Comparator
						.comparing(DadosAlertaTelegram::veiculoId)
						.thenComparing(dado -> dado.evento() == EventoNotificacao.ALERTA_VENCIDO ? 0 : 1)
						.thenComparing(DadosAlertaTelegram::notificacaoId))
				.toList();
		Map<Long, List<DadosAlertaTelegram>> porVeiculo = new LinkedHashMap<>();
		dados.forEach(dado -> porVeiculo.computeIfAbsent(dado.veiculoId(), ignorado -> new ArrayList<>())
				.add(dado));

		StringBuilder mensagem = new StringBuilder("Mantensy — Alertas de manutenção\n\n");
		int indiceVeiculo = 0;
		for (List<DadosAlertaTelegram> alertasVeiculo : porVeiculo.values()) {
			if (indiceVeiculo++ > 0) {
				mensagem.append("\n--------------------------------\n\n");
			}
			DadosAlertaTelegram primeiro = alertasVeiculo.getFirst();
			mensagem.append(primeiro.marca()).append(' ').append(primeiro.modelo()).append('\n')
					.append("Placa: ").append(primeiro.placa()).append('\n')
					.append("Quilometragem atual: ")
					.append(NUMERO.format(primeiro.quilometragemAtual())).append(" km\n");
			adicionarSecao(mensagem, alertasVeiculo, EventoNotificacao.ALERTA_VENCIDO,
					"MANUTENÇÕES VENCIDAS");
			adicionarSecao(mensagem, alertasVeiculo, EventoNotificacao.ALERTA_PROXIMO,
					"MANUTENÇÕES PRÓXIMAS");
		}
		return mensagem.toString().stripTrailing();
	}

	private void adicionarSecao(
			StringBuilder mensagem,
			List<DadosAlertaTelegram> dados,
			EventoNotificacao evento,
			String titulo) {
		List<DadosAlertaTelegram> daSecao = dados.stream()
				.filter(dado -> dado.evento() == evento)
				.toList();
		if (daSecao.isEmpty()) {
			return;
		}
		mensagem.append("\n").append(titulo).append("\n\n");
		for (DadosAlertaTelegram dado : daSecao) {
			mensagem.append("• ").append(dado.nomeItem()).append('\n')
					.append("Motivo: ").append(formatarMotivo(dado.motivo())).append('\n');
			if (dado.motivo() != MotivoAlerta.TEMPO && dado.quilometragemLimite() != null) {
				mensagem.append("Limite: ").append(NUMERO.format(dado.quilometragemLimite()))
						.append(" km\n");
			}
			if (dado.motivo() != MotivoAlerta.QUILOMETRAGEM && dado.dataLimite() != null) {
				mensagem.append("Data limite: ").append(DATA.format(dado.dataLimite())).append('\n');
			}
			mensagem.append('\n');
		}
	}

	private DadosAlertaTelegram converter(Notificacao notificacao) {
		if (!notificacao.getEvento().isAgrupavel() || notificacao.getAlerta() == null) {
			throw new FalhaPermanenteNotificacaoException("Notificação inválida no lote Telegram.");
		}
		Alerta alerta = notificacao.getAlerta();
		ItemRegistro item = alerta.getItemOrigem();
		Veiculo veiculo = item.getRegistro().getVeiculo();
		return new DadosAlertaTelegram(
				notificacao.getId(),
				notificacao.getEvento(),
				veiculo.getId(),
				veiculo.getMarca(),
				veiculo.getModelo(),
				veiculo.getPlaca(),
				veiculo.getQuilometragemAtual(),
				item.getNomeItem(),
				alerta.getMotivo(),
				item.getQuilometragemLimite(),
				item.getDataLimite());
	}

	private String formatarMotivo(MotivoAlerta motivo) {
		return switch (motivo) {
			case QUILOMETRAGEM -> "Quilometragem";
			case TEMPO -> "Tempo";
			case AMBOS -> "Quilometragem e tempo";
		};
	}

	private record DadosAlertaTelegram(
			Long notificacaoId,
			EventoNotificacao evento,
			Long veiculoId,
			String marca,
			String modelo,
			String placa,
			Integer quilometragemAtual,
			String nomeItem,
			MotivoAlerta motivo,
			Integer quilometragemLimite,
			java.time.LocalDate dataLimite) {
	}
}
