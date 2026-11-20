package br.com.mantensy.service;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
@ConditionalOnProperty(prefix = "mantensy.mail", name = "enabled", havingValue = "true")
public class ServicoEmailSmtp implements ServicoEmail {

	private static final String ASSUNTO_CONFIRMACAO = "Confirme seu e-mail no Mantensy";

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
		MimeMessage mensagem = mailSender.createMimeMessage();
		try {
			MimeMessageHelper helper = new MimeMessageHelper(
					mensagem,
					true,
					StandardCharsets.UTF_8.name());
			helper.setFrom(remetente);
			helper.setTo(emailDestinatario);
			helper.setSubject(ASSUNTO_CONFIRMACAO);
			helper.setText(
					criarConteudoTexto(nomeDestinatario, link, validadeHoras),
					criarConteudoHtml(nomeDestinatario, link, validadeHoras));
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

	private String criarConteudoTexto(String nome, String link, long validadeHoras) {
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

	private String criarConteudoHtml(String nome, String link, long validadeHoras) {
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

	private String removerBarraFinal(String url) {
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}
}
