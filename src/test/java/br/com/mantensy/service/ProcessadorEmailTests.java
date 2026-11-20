package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.EventoNotificacao;

@ExtendWith(MockitoExtension.class)
class ProcessadorEmailTests {

	@Mock
	private TokenConfirmacaoEmailService tokenService;

	@Mock
	private ServicoEmail servicoEmail;

	@Test
	void deveGerarTokenSomenteAoProcessarEUsaLoApenasEmMemoria() {
		Usuario usuario = new Usuario();
		usuario.setId(7L);
		usuario.setNome("Maria");
		usuario.setEmail("maria@email.com");
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(EventoNotificacao.CONFIRMACAO_CADASTRO);
		notificacao.setDestino("maria@email.com");
		when(tokenService.gerarParaEnvioCadastro(7L, "maria@email.com"))
				.thenReturn(new TokenConfirmacaoEmailService.TokenGerado(
				"token-puro-somente-em-memoria",
				LocalDateTime.now().plusHours(24),
				24));

		new ProcessadorEmail(tokenService, servicoEmail).processar(notificacao);

		verify(servicoEmail).enviarConfirmacaoCadastro(
				"maria@email.com",
				"Maria",
				"token-puro-somente-em-memoria",
				24);
	}

	@Test
	void deveEnviarAlteracaoSomenteAoEmailPendenteRegistradoNaNotificacao() {
		Usuario usuario = new Usuario();
		usuario.setId(7L);
		usuario.setNome("Maria");
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("novo@email.com");
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL);
		notificacao.setDestino("novo@email.com");
		when(tokenService.gerarParaEnvioAlteracaoEmail(7L, "novo@email.com"))
				.thenReturn(new TokenConfirmacaoEmailService.TokenGerado(
						"token-alteracao",
						LocalDateTime.now().plusHours(24),
						24));

		new ProcessadorEmail(tokenService, servicoEmail).processar(notificacao);

		verify(servicoEmail).enviarConfirmacaoAlteracaoEmail(
				"novo@email.com",
				"Maria",
				"token-alteracao",
				24);
	}

	@Test
	void falhaSmtpNaoDeveAlterarEmailAtualOuPendente() {
		Usuario usuario = new Usuario();
		usuario.setId(7L);
		usuario.setNome("Maria");
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("novo@email.com");
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL);
		notificacao.setDestino("novo@email.com");
		when(tokenService.gerarParaEnvioAlteracaoEmail(7L, "novo@email.com"))
				.thenReturn(new TokenConfirmacaoEmailService.TokenGerado(
						"token-alteracao",
						LocalDateTime.now().plusHours(24),
						24));
		doThrow(new IllegalStateException("SMTP indisponível"))
				.when(servicoEmail).enviarConfirmacaoAlteracaoEmail(
						"novo@email.com",
						"Maria",
						"token-alteracao",
						24);

		assertThrows(
				IllegalStateException.class,
				() -> new ProcessadorEmail(tokenService, servicoEmail).processar(notificacao));

		assertEquals("atual@email.com", usuario.getEmail());
		assertEquals("novo@email.com", usuario.getEmailPendente());
	}
}
