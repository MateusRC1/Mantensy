package br.com.mantensy.service;

import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.enums.EventoNotificacao;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
@ConditionalOnProperty(prefix = "mantensy.mail", name = "enabled", havingValue = "true")
public class ServicoEmailSmtp implements ServicoEmail {

	private static final String ASSUNTO_CONFIRMACAO = "Confirme seu e-mail no Mantensy";
	private static final String ASSUNTO_ALTERACAO = "Confirme a alteração do seu e-mail no Mantensy";
	private static final String ASSUNTO_RESUMO_ALERTAS = "Mantensy — %d %s de manutenção";
	private static final DateTimeFormatter FORMATADOR_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final Comparator<DadosEmailAlerta> ORDENACAO_ALERTAS = Comparator
			.comparingInt((DadosEmailAlerta dados) ->
					dados.evento() == EventoNotificacao.ALERTA_VENCIDO ? 0 : 1)
			.thenComparing(
					DadosEmailAlerta::dataCriacao,
					Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(
					DadosEmailAlerta::notificacaoId,
					Comparator.nullsLast(Comparator.naturalOrder()));

	private final JavaMailSender mailSender;
	private final String remetente;
	private final String frontendUrl;

	public ServicoEmailSmtp(
			JavaMailSender mailSender,
			@Value("${mantensy.mail.from}") String remetente,
			@Value("${mantensy.frontend-url}") String frontendUrl) {
		this.mailSender = mailSender;
		this.remetente = remetente;
		this.frontendUrl = removerBarraFinal(frontendUrl);
	}

	@Override
	public void enviarConfirmacaoCadastro(
			String emailDestinatario,
			String nomeDestinatario,
			String token,
			long validadeHoras) {
		String link = construirLinkConfirmacao(token);
		enviar(
				emailDestinatario,
				ASSUNTO_CONFIRMACAO,
				criarConteudoTextoCadastro(nomeDestinatario, link, validadeHoras),
				criarConteudoHtmlCadastro(nomeDestinatario, link, validadeHoras));
	}

	@Override
	public void enviarConfirmacaoAlteracaoEmail(
			String emailDestinatario,
			String nomeDestinatario,
			String token,
			long validadeHoras) {
		String link = construirLinkConfirmacao(token);
		enviar(
				emailDestinatario,
				ASSUNTO_ALTERACAO,
				criarConteudoTextoAlteracao(nomeDestinatario, link, validadeHoras),
				criarConteudoHtmlAlteracao(nomeDestinatario, link, validadeHoras));
	}

	@Override
	public void enviarResumoAlertas(
			String emailDestinatario,
			String nomeDestinatario,
			List<DadosEmailAlerta> alertas) {
		if (alertas == null || alertas.isEmpty()) {
			throw new IllegalArgumentException("O resumo deve possuir ao menos um alerta.");
		}
		List<GrupoVeiculoEmail> veiculos = agruparPorVeiculo(alertas);
		String substantivo = alertas.size() == 1 ? "alerta" : "alertas";
		enviar(
				emailDestinatario,
				ASSUNTO_RESUMO_ALERTAS.formatted(alertas.size(), substantivo),
				criarConteudoTextoAlertas(nomeDestinatario, alertas.size(), veiculos),
				criarConteudoHtmlAlertas(nomeDestinatario, alertas.size(), veiculos));
	}

	private void enviar(String emailDestinatario, String assunto, String texto, String html) {
		MimeMessage mensagem = mailSender.createMimeMessage();
		try {
			MimeMessageHelper helper = new MimeMessageHelper(
					mensagem,
					true,
					StandardCharsets.UTF_8.name());
			helper.setFrom(remetente);
			helper.setTo(emailDestinatario);
			helper.setSubject(assunto);
			helper.setText(texto, html);
			mailSender.send(mensagem);
		}
		catch (MessagingException exception) {
			throw new IllegalStateException("Não foi possível preparar a mensagem de e-mail.", exception);
		}
	}

	private String construirLinkConfirmacao(String token) {
		return UriComponentsBuilder.fromUriString(frontendUrl)
				.path("/confirmar-email")
				.queryParam("token", token)
				.build()
				.encode()
				.toUriString();
	}

	private String criarConteudoTextoCadastro(String nome, String link, long validadeHoras) {
		return """
				Mantensy

				Olá, %s

				Recebemos um cadastro utilizando este endereço de e-mail.

				Para confirmar sua conta, acesse:
				%s

				O link é válido por %d horas e só pode ser usado para confirmar sua conta.

				Se você não realizou este cadastro, ignore esta mensagem.
				""".formatted(nome, link, validadeHoras);
	}

	private String criarConteudoHtmlCadastro(String nome, String link, long validadeHoras) {
		String nomeSeguro = HtmlUtils.htmlEscape(nome);
		String linkSeguro = HtmlUtils.htmlEscape(link);
		return """
				<!doctype html>
				<html lang="pt-BR">
				<body style="font-family:Arial,sans-serif;color:#1f2937;line-height:1.5">
				  <h1 style="color:#2457c5">Mantensy</h1>
				  <p>Olá, %s</p>
				  <p>Recebemos um cadastro utilizando este endereço de e-mail.</p>
				  <p>
				    <a href="%s" style="display:inline-block;padding:12px 18px;background:#2457c5;color:#fff;text-decoration:none;border-radius:6px">
				      Confirmar minha conta
				    </a>
				  </p>
				  <p>O link é válido por %d horas e só pode ser usado para confirmar sua conta.</p>
				  <p>Se você não realizou este cadastro, ignore esta mensagem.</p>
				</body>
				</html>
				""".formatted(nomeSeguro, linkSeguro, validadeHoras);
	}

	private String criarConteudoTextoAlteracao(String nome, String link, long validadeHoras) {
		return """
				Mantensy

				Olá, %s

				Recebemos uma solicitação para alterar o e-mail da sua conta para este endereço.

				Para confirmar a alteração, utilize o link:
				%s

				O link é válido por %d horas.

				Se você não solicitou esta alteração, ignore esta mensagem.
				""".formatted(nome, link, validadeHoras);
	}

	private String criarConteudoHtmlAlteracao(String nome, String link, long validadeHoras) {
		String nomeSeguro = HtmlUtils.htmlEscape(nome);
		String linkSeguro = HtmlUtils.htmlEscape(link);
		return """
				<!doctype html>
				<html lang="pt-BR">
				<body style="font-family:Arial,sans-serif;color:#1f2937;line-height:1.5">
				  <h1 style="color:#2457c5">Mantensy</h1>
				  <p>Olá, %s</p>
				  <p>Recebemos uma solicitação para alterar o e-mail da sua conta para este endereço.</p>
				  <p>
				    <a href="%s" style="display:inline-block;padding:12px 18px;background:#2457c5;color:#fff;text-decoration:none;border-radius:6px">
				      Confirmar alteração de e-mail
				    </a>
				  </p>
				  <p>O link é válido por %d horas.</p>
				  <p>Se você não solicitou esta alteração, ignore esta mensagem.</p>
				</body>
				</html>
				""".formatted(nomeSeguro, linkSeguro, validadeHoras);
	}

	private String criarConteudoTextoAlertas(
			String nomeDestinatario,
			int quantidade,
			List<GrupoVeiculoEmail> veiculos) {
		StringBuilder conteudo = new StringBuilder();
		conteudo.append("Mantensy\n\n")
				.append("Olá, ").append(nomeDestinatario).append(".\n\n")
				.append("Você possui ").append(quantidade)
				.append(quantidade == 1 ? " alerta" : " alertas")
				.append(" de manutenção.\n");
		for (GrupoVeiculoEmail veiculo : veiculos) {
			conteudo.append("\n================================\n\n")
					.append(veiculo.marca()).append(" ").append(veiculo.modelo()).append("\n\n")
					.append("Placa:\n").append(veiculo.placa()).append("\n\n")
					.append("Quilometragem atual:\n")
					.append(formatarQuilometragem(veiculo.quilometragemAtual())).append(" km\n");
			adicionarCategoriaTexto(
					conteudo,
					"MANUTENÇÕES VENCIDAS",
					veiculo.alertas().stream()
							.filter(this::isVencido)
							.toList());
			adicionarCategoriaTexto(
					conteudo,
					"MANUTENÇÕES PRÓXIMAS",
					veiculo.alertas().stream()
							.filter(dados -> !isVencido(dados))
							.toList());
		}
		return conteudo.toString();
	}

	private String criarConteudoHtmlAlertas(
			String nomeDestinatario,
			int quantidade,
			List<GrupoVeiculoEmail> veiculos) {
		StringBuilder secoes = new StringBuilder();
		for (GrupoVeiculoEmail veiculo : veiculos) {
			secoes.append("<section style=\"margin:24px 0;padding:18px;border:1px solid #d1d5db;border-radius:8px\">")
					.append("<h2 style=\"margin-top:0\">")
					.append(HtmlUtils.htmlEscape(veiculo.marca())).append(" ")
					.append(HtmlUtils.htmlEscape(veiculo.modelo())).append("</h2>")
					.append("<p><strong>Placa:</strong><br>")
					.append(HtmlUtils.htmlEscape(veiculo.placa())).append("</p>")
					.append("<p><strong>Quilometragem atual:</strong><br>")
					.append(formatarQuilometragem(veiculo.quilometragemAtual())).append(" km</p>");
			adicionarCategoriaHtml(
					secoes,
					"MANUTENÇÕES VENCIDAS",
					veiculo.alertas().stream().filter(this::isVencido).toList());
			adicionarCategoriaHtml(
					secoes,
					"MANUTENÇÕES PRÓXIMAS",
					veiculo.alertas().stream().filter(dados -> !isVencido(dados)).toList());
			secoes.append("</section>");
		}

		return """
				<!doctype html>
				<html lang="pt-BR">
				<body style="font-family:Arial,sans-serif;color:#1f2937;line-height:1.5">
				  <h1 style="color:#2457c5">Mantensy</h1>
				  <p>Olá, %s.</p>
				  <p>Você possui %d %s de manutenção.</p>
				  %s
				</body>
				</html>
				""".formatted(
				HtmlUtils.htmlEscape(nomeDestinatario),
				quantidade,
				quantidade == 1 ? "alerta" : "alertas",
				secoes);
	}

	private void adicionarCategoriaTexto(
			StringBuilder conteudo,
			String titulo,
			List<DadosEmailAlerta> alertas) {
		if (alertas.isEmpty()) {
			return;
		}
		conteudo.append("\n").append(titulo).append("\n");
		for (DadosEmailAlerta dados : alertas) {
			conteudo.append("\n- ").append(dados.nomeItem()).append("\n")
					.append("  Motivo: ").append(formatarMotivo(dados)).append("\n");
			adicionarLimitesTexto(conteudo, dados);
		}
	}

	private void adicionarLimitesTexto(StringBuilder conteudo, DadosEmailAlerta dados) {
		if (incluiQuilometragem(dados)) {
			conteudo.append("  Limite: ")
					.append(formatarQuilometragem(dados.quilometragemLimite())).append(" km\n");
		}
		if (incluiTempo(dados)) {
			conteudo.append("  Data limite: ")
					.append(dados.dataLimite().format(FORMATADOR_DATA)).append("\n");
		}
	}

	private void adicionarCategoriaHtml(
			StringBuilder conteudo,
			String titulo,
			List<DadosEmailAlerta> alertas) {
		if (alertas.isEmpty()) {
			return;
		}
		conteudo.append("<h3 style=\"margin-bottom:8px\">")
				.append(titulo).append("</h3><ul style=\"padding-left:20px\">");
		for (DadosEmailAlerta dados : alertas) {
			conteudo.append("<li style=\"margin-bottom:12px\"><strong>")
					.append(HtmlUtils.htmlEscape(dados.nomeItem())).append("</strong><br>")
					.append("Motivo: ").append(formatarMotivo(dados));
			if (incluiQuilometragem(dados)) {
				conteudo.append("<br>Limite: ")
						.append(formatarQuilometragem(dados.quilometragemLimite())).append(" km");
			}
			if (incluiTempo(dados)) {
				conteudo.append("<br>Data limite: ")
						.append(dados.dataLimite().format(FORMATADOR_DATA));
			}
			conteudo.append("</li>");
		}
		conteudo.append("</ul>");
	}

	private List<GrupoVeiculoEmail> agruparPorVeiculo(List<DadosEmailAlerta> alertas) {
		Map<Long, List<DadosEmailAlerta>> porVeiculo = alertas.stream()
				.collect(Collectors.groupingBy(DadosEmailAlerta::veiculoId));
		List<GrupoVeiculoEmail> veiculos = new ArrayList<>();
		porVeiculo.forEach((veiculoId, itens) -> {
			List<DadosEmailAlerta> ordenados = itens.stream().sorted(ORDENACAO_ALERTAS).toList();
			DadosEmailAlerta referencia = ordenados.getFirst();
			veiculos.add(new GrupoVeiculoEmail(
					veiculoId,
					referencia.marca(),
					referencia.modelo(),
					referencia.placa(),
					referencia.quilometragemAtual(),
					ordenados));
		});
		veiculos.sort(Comparator
				.comparing(GrupoVeiculoEmail::marca, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(GrupoVeiculoEmail::modelo, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(GrupoVeiculoEmail::placa, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(GrupoVeiculoEmail::veiculoId));
		return veiculos;
	}

	private boolean isVencido(DadosEmailAlerta dados) {
		return dados.evento() == EventoNotificacao.ALERTA_VENCIDO;
	}

	private String formatarQuilometragem(Integer quilometragem) {
		return NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"))
				.format(quilometragem);
	}

	private boolean incluiQuilometragem(DadosEmailAlerta dados) {
		return dados.motivo() != MotivoAlerta.TEMPO
				&& dados.quilometragemLimite() != null;
	}

	private boolean incluiTempo(DadosEmailAlerta dados) {
		return dados.motivo() != MotivoAlerta.QUILOMETRAGEM
				&& dados.dataLimite() != null;
	}

	private String formatarMotivo(DadosEmailAlerta dados) {
		return switch (dados.motivo()) {
			case QUILOMETRAGEM -> "Quilometragem";
			case TEMPO -> "Tempo";
			case AMBOS -> "Quilometragem e tempo";
		};
	}

	private String removerBarraFinal(String url) {
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}

	private record GrupoVeiculoEmail(
			Long veiculoId,
			String marca,
			String modelo,
			String placa,
			Integer quilometragemAtual,
			List<DadosEmailAlerta> alertas) {
	}
}
