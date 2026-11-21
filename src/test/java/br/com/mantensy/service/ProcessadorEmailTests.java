package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;

@ExtendWith(MockitoExtension.class)
class ProcessadorEmailTests {

	@Mock
	private TokenConfirmacaoEmailService tokenService;
	@Mock
	private ServicoEmail servicoEmail;

	private ProcessadorEmail processador;

	@BeforeEach
	void configurar() {
		processador = new ProcessadorEmail(tokenService, servicoEmail);
	}

	@Test
	void confirmacaoCadastroDeveContinuarIndividual() {
		Usuario usuario = criarUsuario();
		Notificacao notificacao = criarNotificacaoIndividual(
				usuario,
				EventoNotificacao.CONFIRMACAO_CADASTRO,
				"maria@email.com");
		when(tokenService.gerarParaEnvioCadastro(7L, "maria@email.com"))
				.thenReturn(new TokenConfirmacaoEmailService.TokenGerado(
						"token-puro-somente-em-memoria",
						LocalDateTime.now().plusHours(24),
						24));

		processador.processar(loteIndividual(notificacao));

		verify(servicoEmail).enviarConfirmacaoCadastro(
				"maria@email.com",
				"Maria",
				"token-puro-somente-em-memoria",
				24);
		verify(servicoEmail, never()).enviarResumoAlertas(any(), any(), any());
	}

	@Test
	void confirmacaoAlteracaoDeveContinuarNoEmailPendenteRegistrado() {
		Usuario usuario = criarUsuario();
		usuario.setEmail("atual@email.com");
		usuario.setEmailPendente("novo@email.com");
		Notificacao notificacao = criarNotificacaoIndividual(
				usuario,
				EventoNotificacao.CONFIRMACAO_ALTERACAO_EMAIL,
				"novo@email.com");
		when(tokenService.gerarParaEnvioAlteracaoEmail(7L, "novo@email.com"))
				.thenReturn(new TokenConfirmacaoEmailService.TokenGerado(
						"token-alteracao",
						LocalDateTime.now().plusHours(24),
						24));

		processador.processar(loteIndividual(notificacao));

		verify(servicoEmail).enviarConfirmacaoAlteracaoEmail(
				"novo@email.com", "Maria", "token-alteracao", 24);
	}

	@Test
	void dezAlertasDevemProduzirUmaEntregaComDezItens() {
		Usuario usuario = criarUsuario();
		List<Notificacao> notificacoes = new ArrayList<>();
		for (int indice = 0; indice < 10; indice++) {
			notificacoes.add(criarNotificacaoAlerta(
					(long) indice + 1,
					usuario,
					indice < 5 ? EventoNotificacao.ALERTA_VENCIDO : EventoNotificacao.ALERTA_PROXIMO,
					indice < 6 ? 10L : 20L,
					indice < 6 ? "Corolla" : "Polo"));
		}

		processador.processar(new LoteNotificacao(usuario, CanalNotificacao.EMAIL, notificacoes));

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<DadosEmailAlerta>> captor = ArgumentCaptor.forClass(List.class);
		verify(servicoEmail).enviarResumoAlertas(
				org.mockito.ArgumentMatchers.eq("atual@email.com"),
				org.mockito.ArgumentMatchers.eq("Maria"),
				captor.capture());
		assertEquals(10, captor.getValue().size());
		assertEquals(5, captor.getValue().stream()
				.filter(dados -> dados.evento() == EventoNotificacao.ALERTA_VENCIDO)
				.count());
		assertEquals(2, captor.getValue().stream().map(DadosEmailAlerta::veiculoId).distinct().count());
	}

	@Test
	void loteDeveUtilizarEmailAtualConfirmadoENaoEmailPendente() {
		Usuario usuario = criarUsuario();
		usuario.setEmailPendente("nao-confirmado@email.com");
		Notificacao notificacao = criarNotificacaoAlerta(
				1L, usuario, EventoNotificacao.ALERTA_PROXIMO, 10L, "Corolla");

		processador.processar(new LoteNotificacao(
				usuario,
				CanalNotificacao.EMAIL,
				List.of(notificacao)));

		verify(servicoEmail).enviarResumoAlertas(
				org.mockito.ArgumentMatchers.eq("atual@email.com"),
				org.mockito.ArgumentMatchers.eq("Maria"),
				any());
	}

	@Test
	void falhaSmtpNoResumoNaoDeveAlterarUsuario() {
		Usuario usuario = criarUsuario();
		usuario.setEmailPendente("novo@email.com");
		Notificacao notificacao = criarNotificacaoAlerta(
				1L, usuario, EventoNotificacao.ALERTA_VENCIDO, 10L, "Corolla");
		doThrow(new IllegalStateException("SMTP indisponível"))
				.when(servicoEmail).enviarResumoAlertas(
						org.mockito.ArgumentMatchers.eq("atual@email.com"),
						org.mockito.ArgumentMatchers.eq("Maria"),
						any());

		assertThrows(
				IllegalStateException.class,
				() -> processador.processar(new LoteNotificacao(
						usuario,
						CanalNotificacao.EMAIL,
						List.of(notificacao))));

		assertEquals("atual@email.com", usuario.getEmail());
		assertEquals("novo@email.com", usuario.getEmailPendente());
	}

	@Test
	void emailNaoConfirmadoDeveFalharPermanentementeSemEnviarResumo() {
		Usuario usuario = criarUsuario();
		usuario.setEmailVerificado(false);
		Notificacao notificacao = criarNotificacaoAlerta(
				1L, usuario, EventoNotificacao.ALERTA_PROXIMO, 10L, "Corolla");

		assertThrows(
				FalhaPermanenteNotificacaoException.class,
				() -> processador.processar(new LoteNotificacao(
						usuario,
						CanalNotificacao.EMAIL,
						List.of(notificacao))));

		verify(servicoEmail, never()).enviarResumoAlertas(any(), any(), any());
	}

	private LoteNotificacao loteIndividual(Notificacao notificacao) {
		return new LoteNotificacao(
				notificacao.getUsuarioDestinatario(),
				notificacao.getCanal(),
				List.of(notificacao));
	}

	private Notificacao criarNotificacaoIndividual(
			Usuario usuario,
			EventoNotificacao evento,
			String destino) {
		Notificacao notificacao = new Notificacao();
		notificacao.setId(1L);
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setEvento(evento);
		notificacao.setDestino(destino);
		return notificacao;
	}

	private Notificacao criarNotificacaoAlerta(
			Long notificacaoId,
			Usuario usuario,
			EventoNotificacao evento,
			Long veiculoId,
			String modelo) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(veiculoId);
		veiculo.setMarca(modelo.equals("Polo") ? "Volkswagen" : "Toyota");
		veiculo.setModelo(modelo);
		veiculo.setPlaca(modelo.equals("Polo") ? "DEF4G56" : "ABC1D23");
		veiculo.setQuilometragemAtual(modelo.equals("Polo") ? 72500 : 59500);
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem("Item " + notificacaoId);
		item.setQuilometragemLimite(60000);
		item.setDataLimite(LocalDate.of(2026, 12, 1));
		Alerta alerta = new Alerta();
		alerta.setItemOrigem(item);
		alerta.setMotivo(MotivoAlerta.AMBOS);
		Notificacao notificacao = new Notificacao();
		notificacao.setId(notificacaoId);
		notificacao.setDataCriacao(LocalDateTime.of(2026, 11, 19, 19, 0).plusSeconds(notificacaoId));
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setEvento(evento);
		notificacao.setAlerta(alerta);
		return notificacao;
	}

	private Usuario criarUsuario() {
		Usuario usuario = new Usuario();
		usuario.setId(7L);
		usuario.setNome("Maria");
		usuario.setEmail("atual@email.com");
		usuario.setEmailVerificado(true);
		usuario.setAtivo(true);
		return usuario;
	}
}
