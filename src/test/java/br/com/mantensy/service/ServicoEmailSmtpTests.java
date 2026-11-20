package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

@ExtendWith(MockitoExtension.class)
class ServicoEmailSmtpTests {

	@Mock
	private JavaMailSender mailSender;

	@Test
	void deveMontarEmailComConteudoMinimoELinkDeConfirmacao() throws Exception {
		MimeMessage mensagem = new MimeMessage(Session.getInstance(new Properties()));
		when(mailSender.createMimeMessage()).thenReturn(mensagem);
		ServicoEmailSmtp service = new ServicoEmailSmtp(
				mailSender,
				"no-reply@mantensy.local",
				"http://localhost:5173/");

		service.enviarConfirmacaoCadastro(
				"usuario@email.com",
				"Usuário Teste",
				"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
				24);

		verify(mailSender).send(mensagem);
		assertEquals("Confirme seu e-mail no Mantensy", mensagem.getSubject());
		assertEquals("usuario@email.com", mensagem.getRecipients(Message.RecipientType.TO)[0].toString());
		String conteudo = extrairConteudo(mensagem.getContent());
		assertTrue(conteudo.contains("Mantensy"));
		assertTrue(conteudo.contains("válido por 24 horas"));
		assertTrue(conteudo.contains("/confirmar-email?token=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"));
		assertTrue(conteudo.contains("Ignore esta mensagem") || conteudo.contains("ignore esta mensagem"));
	}

	@Test
	void deveMontarEmailDeAlteracaoParaONovoEndereco() throws Exception {
		MimeMessage mensagem = new MimeMessage(Session.getInstance(new Properties()));
		when(mailSender.createMimeMessage()).thenReturn(mensagem);
		ServicoEmailSmtp service = new ServicoEmailSmtp(
				mailSender,
				"no-reply@mantensy.local",
				"http://localhost:5173");

		service.enviarConfirmacaoAlteracaoEmail(
				"novo@email.com",
				"Usuário Teste",
				"BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
				24);

		verify(mailSender).send(mensagem);
		assertEquals("Confirme a alteração do seu e-mail no Mantensy", mensagem.getSubject());
		assertEquals("novo@email.com", mensagem.getRecipients(Message.RecipientType.TO)[0].toString());
		String conteudo = extrairConteudo(mensagem.getContent());
		assertTrue(conteudo.contains("alterar o e-mail da sua conta"));
		assertTrue(conteudo.contains("/confirmar-email?token=BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"));
		assertTrue(conteudo.contains("ignore esta mensagem"));
	}

	private String extrairConteudo(Object parte) throws Exception {
		if (parte instanceof Multipart multipart) {
			StringBuilder conteudo = new StringBuilder();
			for (int indice = 0; indice < multipart.getCount(); indice++) {
				conteudo.append(extrairConteudo(multipart.getBodyPart(indice).getContent()));
			}
			return conteudo.toString();
		}
		return parte.toString();
	}
}
