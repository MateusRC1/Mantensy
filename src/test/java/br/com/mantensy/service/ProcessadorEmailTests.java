package br.com.mantensy.service;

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
		when(tokenService.gerarParaEnvio(7L)).thenReturn(new TokenConfirmacaoEmailService.TokenGerado(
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
}
