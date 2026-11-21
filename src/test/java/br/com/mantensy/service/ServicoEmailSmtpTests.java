package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

@ExtendWith(MockitoExtension.class)
class ServicoEmailSmtpTests {

	@Mock
	private JavaMailSender mailSender;

	@Test
	void deveManterEmailDeConfirmacaoDeCadastro() throws Exception {
		MimeMessage mensagem = prepararMensagem();
		criarService().enviarConfirmacaoCadastro(
				"usuario@email.com",
				"Usuário Teste",
				"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
				24);

		verify(mailSender).send(mensagem);
		assertEquals("Confirme seu e-mail no Mantensy", mensagem.getSubject());
		assertEquals("usuario@email.com", mensagem.getRecipients(Message.RecipientType.TO)[0].toString());
		String conteudo = extrairConteudo(mensagem.getContent());
		assertTrue(conteudo.contains("válido por 24 horas"));
		assertTrue(conteudo.contains("/confirmar-email?token=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"));
	}

	@Test
	void deveManterEmailDeConfirmacaoDeAlteracao() throws Exception {
		MimeMessage mensagem = prepararMensagem();
		criarService().enviarConfirmacaoAlteracaoEmail(
				"novo@email.com",
				"Usuário Teste",
				"BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
				24);

		verify(mailSender).send(mensagem);
		assertEquals("Confirme a alteração do seu e-mail no Mantensy", mensagem.getSubject());
		String conteudo = extrairConteudo(mensagem.getContent());
		assertTrue(conteudo.contains("alterar o e-mail da sua conta"));
		assertTrue(conteudo.contains("/confirmar-email?token=BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"));
	}

	@Test
	void deveMontarResumoAgrupadoPorVeiculoComVencidasPrimeiro() throws Exception {
		MimeMessage mensagem = prepararMensagem();
		List<DadosEmailAlerta> alertas = List.of(
				criarDados(1L, EventoNotificacao.ALERTA_PROXIMO, 10L,
						"Volkswagen", "Polo", "ABC1D23", "Filtro de óleo", MotivoAlerta.QUILOMETRAGEM),
				criarDados(2L, EventoNotificacao.ALERTA_VENCIDO, 10L,
						"Volkswagen", "Polo", "ABC1D23", "Correia dentada", MotivoAlerta.AMBOS),
				criarDados(3L, EventoNotificacao.ALERTA_PROXIMO, 20L,
						"Chevrolet", "Onix", "DEF4G56", "Fluido de freio", MotivoAlerta.TEMPO));

		criarService().enviarResumoAlertas("usuario@email.com", "Mateus", alertas);

		assertEquals("Mantensy — 3 alertas de manutenção", mensagem.getSubject());
		String conteudo = extrairConteudo(mensagem.getContent());
		assertTrue(conteudo.contains("Olá, Mateus"));
		assertTrue(conteudo.contains("Volkswagen"));
		assertTrue(conteudo.contains("Polo"));
		assertTrue(conteudo.contains("ABC1D23"));
		assertTrue(conteudo.contains("Chevrolet"));
		assertTrue(conteudo.contains("Onix"));
		assertTrue(conteudo.contains("Correia dentada"));
		assertTrue(conteudo.contains("Filtro de óleo"));
		int inicioPolo = conteudo.indexOf("Volkswagen");
		assertTrue(conteudo.indexOf("MANUTENÇÕES VENCIDAS", inicioPolo)
				< conteudo.indexOf("MANUTENÇÕES PRÓXIMAS", inicioPolo));
		assertEquals(4, contarOcorrencias(conteudo, "72.500 km"));
		assertFalse(conteudo.toLowerCase().contains("valortotal"));
		assertFalse(conteudo.toLowerCase().contains("valorunitario"));
		assertFalse(conteudo.toLowerCase().contains("empresa"));
		assertFalse(conteudo.contains("veiculoId"));
	}

	@Test
	void deveMostrarLimitesConformeMotivoSemRepetirQuilometragemAtualPorItem() throws Exception {
		MimeMessage mensagem = prepararMensagem();
		List<DadosEmailAlerta> alertas = List.of(
				criarDados(1L, EventoNotificacao.ALERTA_VENCIDO, 10L,
						"Volkswagen", "Polo", "ABC1D23", "Item KM", MotivoAlerta.QUILOMETRAGEM),
				criarDados(2L, EventoNotificacao.ALERTA_PROXIMO, 10L,
						"Volkswagen", "Polo", "ABC1D23", "Item Tempo", MotivoAlerta.TEMPO),
				criarDados(3L, EventoNotificacao.ALERTA_PROXIMO, 10L,
						"Volkswagen", "Polo", "ABC1D23", "Item Ambos", MotivoAlerta.AMBOS));

		criarService().enviarResumoAlertas("usuario@email.com", "Mateus", alertas);

		String conteudo = extrairConteudo(mensagem.getContent());
		assertTrue(conteudo.contains("60.000 km"));
		assertTrue(conteudo.contains("20/12/2026"));
		assertEquals(2, contarOcorrencias(conteudo, "72.500 km"));
	}

	@Test
	void umAlertaDeveUsarMesmoTemplateDeResumo() throws Exception {
		MimeMessage mensagem = prepararMensagem();

		criarService().enviarResumoAlertas(
				"usuario@email.com",
				"Mateus",
				List.of(criarDados(
						1L,
						EventoNotificacao.ALERTA_PROXIMO,
						10L,
						"Volkswagen",
						"Polo",
						"ABC1D23",
						"Filtro de óleo",
						MotivoAlerta.QUILOMETRAGEM)));

		assertEquals("Mantensy — 1 alerta de manutenção", mensagem.getSubject());
		assertTrue(extrairConteudo(mensagem.getContent()).contains("Você possui 1 alerta"));
	}

	private DadosEmailAlerta criarDados(
			Long notificacaoId,
			EventoNotificacao evento,
			Long veiculoId,
			String marca,
			String modelo,
			String placa,
			String item,
			MotivoAlerta motivo) {
		return new DadosEmailAlerta(
				notificacaoId,
				LocalDateTime.of(2026, 11, 19, 19, 0).plusSeconds(notificacaoId),
				evento,
				veiculoId,
				marca,
				modelo,
				placa,
				item,
				motivo,
				60000,
				72500,
				LocalDate.of(2026, 12, 20));
	}

	private MimeMessage prepararMensagem() {
		MimeMessage mensagem = new MimeMessage(Session.getInstance(new Properties()));
		when(mailSender.createMimeMessage()).thenReturn(mensagem);
		return mensagem;
	}

	private ServicoEmailSmtp criarService() {
		return new ServicoEmailSmtp(
				mailSender,
				"no-reply@mantensy.local",
				"http://localhost:5173");
	}

	private int contarOcorrencias(String texto, String trecho) {
		return (texto.length() - texto.replace(trecho, "").length()) / trecho.length();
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
