package br.com.mantensy.service;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import br.com.mantensy.enums.MotivoAlerta;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
@ConditionalOnProperty(prefix = "mantensy.mail", name = "enabled", havingValue = "true")
public class ServicoEmailSmtp implements ServicoEmail {

	private static final String ASSUNTO_CONFIRMACAO = "Confirme seu e-mail no Mantensy";
	private static final String ASSUNTO_ALTERACAO = "Confirme a alteração do seu e-mail no Mantensy";
	private static final String ASSUNTO_ALERTA_PROXIMO = "Mantensy — Manutenção próxima";
	private static final String ASSUNTO_ALERTA_VENCIDO = "Mantensy — Manutenção vencida";
	private static final DateTimeFormatter FORMATADOR_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
	public void enviarAlertaProximo(DadosEmailAlerta dados) {
		enviar(
				dados.emailDestinatario(),
				ASSUNTO_ALERTA_PROXIMO,
				criarConteudoTextoAlerta(dados, false),
				criarConteudoHtmlAlerta(dados, false));
	}

	@Override
	public void enviarAlertaVencido(DadosEmailAlerta dados) {
		enviar(
				dados.emailDestinatario(),
				ASSUNTO_ALERTA_VENCIDO,
				criarConteudoTextoAlerta(dados, true),
				criarConteudoHtmlAlerta(dados, true));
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
			throw new IllegalStateException("Não foi possível preparar a mensagem de confirmação.", exception);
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

	private String criarConteudoTextoAlerta(DadosEmailAlerta dados, boolean vencido) {
		StringBuilder conteudo = new StringBuilder();
		conteudo.append("Mantensy\n\n")
				.append("Olá, ").append(dados.nomeDestinatario()).append(".\n\n")
				.append(vencido
						? "A manutenção abaixo atingiu ou ultrapassou o limite recomendado.\n\n"
						: "Uma manutenção do seu veículo está se aproximando do limite recomendado.\n\n")
				.append("Veículo:\n")
				.append(dados.marca()).append(" ").append(dados.modelo()).append("\n")
				.append(dados.placa()).append("\n\n")
				.append("Item:\n").append(dados.nomeItem()).append("\n\n")
				.append("Motivo:\n").append(formatarMotivo(dados)).append("\n");
		adicionarLimitesTexto(conteudo, dados);
		return conteudo.toString();
	}

	private String criarConteudoHtmlAlerta(DadosEmailAlerta dados, boolean vencido) {
		StringBuilder detalhes = new StringBuilder();
		if (incluiQuilometragem(dados)) {
			detalhes.append("<p><strong>Limite:</strong> ")
					.append(dados.quilometragemLimite()).append(" km<br>")
					.append("<strong>Quilometragem atual:</strong> ")
					.append(dados.quilometragemAtual()).append(" km</p>");
		}
		if (incluiTempo(dados)) {
			detalhes.append("<p><strong>Data limite:</strong> ")
					.append(dados.dataLimite().format(FORMATADOR_DATA)).append("</p>");
		}

		return """
				<!doctype html>
				<html lang="pt-BR">
				<body style="font-family:Arial,sans-serif;color:#1f2937;line-height:1.5">
				  <h1 style="color:#2457c5">Mantensy</h1>
				  <p>Olá, %s.</p>
				  <p>%s</p>
				  <p><strong>Veículo:</strong><br>%s %s<br>%s</p>
				  <p><strong>Item:</strong><br>%s</p>
				  <p><strong>Motivo:</strong><br>%s</p>
				  %s
				</body>
				</html>
				""".formatted(
				HtmlUtils.htmlEscape(dados.nomeDestinatario()),
				vencido
						? "A manutenção abaixo atingiu ou ultrapassou o limite recomendado."
						: "Uma manutenção do seu veículo está se aproximando do limite recomendado.",
				HtmlUtils.htmlEscape(dados.marca()),
				HtmlUtils.htmlEscape(dados.modelo()),
				HtmlUtils.htmlEscape(dados.placa()),
				HtmlUtils.htmlEscape(dados.nomeItem()),
				formatarMotivo(dados),
				detalhes);
	}

	private void adicionarLimitesTexto(StringBuilder conteudo, DadosEmailAlerta dados) {
		if (incluiQuilometragem(dados)) {
			conteudo.append("\nLimite:\n").append(dados.quilometragemLimite()).append(" km\n")
					.append("Quilometragem atual:\n")
					.append(dados.quilometragemAtual()).append(" km\n");
		}
		if (incluiTempo(dados)) {
			conteudo.append("\nData limite:\n")
					.append(dados.dataLimite().format(FORMATADOR_DATA)).append("\n");
		}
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
}
