package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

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

	@Test
	void deveProcessarAlertaProximoComEmailAtualConfirmado() {
		Notificacao notificacao = criarNotificacaoAlerta(EventoNotificacao.ALERTA_PROXIMO);

		new ProcessadorEmail(tokenService, servicoEmail).processar(notificacao);

		org.mockito.ArgumentCaptor<DadosEmailAlerta> captor =
				org.mockito.ArgumentCaptor.forClass(DadosEmailAlerta.class);
		verify(servicoEmail).enviarAlertaProximo(captor.capture());
		DadosEmailAlerta dados = captor.getValue();
		assertEquals("atual@email.com", dados.emailDestinatario());
		assertEquals("Toyota", dados.marca());
		assertEquals("Corolla", dados.modelo());
		assertEquals("ABC1D23", dados.placa());
		assertEquals("Óleo do motor", dados.nomeItem());
		assertEquals(MotivoAlerta.AMBOS, dados.motivo());
		assertEquals(60000, dados.quilometragemLimite());
		assertEquals(59500, dados.quilometragemAtual());
	}

	@Test
	void deveProcessarAlertaVencidoSemGerarTokenDeConfirmacao() {
		Notificacao notificacao = criarNotificacaoAlerta(EventoNotificacao.ALERTA_VENCIDO);

		new ProcessadorEmail(tokenService, servicoEmail).processar(notificacao);

		verify(servicoEmail).enviarAlertaVencido(any(DadosEmailAlerta.class));
		verify(tokenService, org.mockito.Mockito.never())
				.gerarParaEnvioCadastro(any(), any());
	}

	@Test
	void emailNaoConfirmadoDeveFalharPermanentementeSemEnviar() {
		Notificacao notificacao = criarNotificacaoAlerta(EventoNotificacao.ALERTA_PROXIMO);
		notificacao.getUsuarioDestinatario().setEmailVerificado(false);

		assertThrows(
				FalhaPermanenteNotificacaoException.class,
				() -> new ProcessadorEmail(tokenService, servicoEmail).processar(notificacao));

		verify(servicoEmail, org.mockito.Mockito.never()).enviarAlertaProximo(any());
	}

	private Notificacao criarNotificacaoAlerta(EventoNotificacao evento) {
		Usuario usuario = new Usuario();
		usuario.setId(7L);
		usuario.setNome("Maria");
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("nao-confirmado@email.com");
		usuario.setEmailVerificado(true);
		usuario.setAtivo(true);
		Veiculo veiculo = new Veiculo();
		veiculo.setMarca("Toyota");
		veiculo.setModelo("Corolla");
		veiculo.setPlaca("ABC1D23");
		veiculo.setQuilometragemAtual(59500);
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem("Óleo do motor");
		item.setQuilometragemLimite(60000);
		item.setDataLimite(java.time.LocalDate.of(2026, 12, 1));
		Alerta alerta = new Alerta();
		alerta.setItemOrigem(item);
		alerta.setMotivo(MotivoAlerta.AMBOS);
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(evento);
		notificacao.setAlerta(alerta);
		return notificacao;
	}
}
