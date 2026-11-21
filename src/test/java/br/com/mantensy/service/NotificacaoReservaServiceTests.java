package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class NotificacaoReservaServiceTests {

	@Mock
	private NotificacaoRepository notificacaoRepository;
	@Mock
	private UsuarioRepository usuarioRepository;

	private Clock clock;
	private Usuario usuario;

	@BeforeEach
	void configurar() {
		clock = Clock.fixed(Instant.parse("2026-11-19T20:00:00Z"), ZoneOffset.UTC);
		usuario = criarUsuario(7L);
	}

	@Test
	void deveReservarDezAlertasDoMesmoUsuarioEmUmLote() {
		NotificacaoReservaService service = criarService(5, 50);
		List<Notificacao> notificacoes = criarNotificacoesAlerta(10, usuario, 1L);
		prepararPrimeira(notificacoes.getFirst());
		when(notificacaoRepository.findAgrupaveisDoGrupoParaProcessamento(
				eq(StatusNotificacao.PENDENTE), any(), any(), anyCollection(),
				eq(7L), eq(CanalNotificacao.EMAIL), eq(1L), any()))
				.thenReturn(notificacoes.subList(1, 10));

		LoteNotificacao lote = service.reservarProximoLote().orElseThrow();

		assertEquals(10, lote.notificacoes().size());
		notificacoes.forEach(notificacao -> {
			assertEquals(StatusNotificacao.PROCESSANDO, notificacao.getStatus());
			assertEquals(1, notificacao.getTentativas());
		});
		verify(usuarioRepository).findByIdParaAtualizacao(7L);
	}

	@Test
	void confirmacaoDeveIgnorarJanelaESerReservadaIndividualmente() {
		NotificacaoReservaService service = criarService(5, 50);
		Notificacao confirmacao = criarNotificacao(
				1L, usuario, EventoNotificacao.CONFIRMACAO_CADASTRO);
		confirmacao.setDataCriacao(LocalDateTime.of(2026, 11, 19, 20, 0));
		prepararPrimeira(confirmacao);

		LoteNotificacao lote = service.reservarProximoLote().orElseThrow();

		assertEquals(1, lote.notificacoes().size());
		verify(notificacaoRepository, never()).findAgrupaveisDoGrupoParaProcessamento(
				any(), any(), any(), anyCollection(), any(), any(), any(), any());
	}

	@Test
	void consultaDeveAplicarJanelaSemSleepReal() {
		NotificacaoReservaService service = criarService(5, 50);
		when(notificacaoRepository.findPrimeiraElegivelParaProcessamento(
				eq(StatusNotificacao.PENDENTE),
				eq(LocalDateTime.of(2026, 11, 19, 20, 0)),
				eq(LocalDateTime.of(2026, 11, 19, 19, 59, 55)),
				anyCollection(),
				any())).thenReturn(List.of());

		assertTrue(service.reservarProximoLote().isEmpty());
	}

	@Test
	void limiteTresDeveReservarNoMaximoTresAlertas() {
		NotificacaoReservaService service = criarService(5, 3);
		List<Notificacao> notificacoes = criarNotificacoesAlerta(3, usuario, 1L);
		prepararPrimeira(notificacoes.getFirst());
		when(notificacaoRepository.findAgrupaveisDoGrupoParaProcessamento(
				any(), any(), any(), anyCollection(), any(), any(), any(), any()))
				.thenReturn(notificacoes.subList(1, 3));

		LoteNotificacao lote = service.reservarProximoLote().orElseThrow();

		assertEquals(3, lote.notificacoes().size());
	}

	@Test
	void canalDeveFazerParteDaConsultaDoGrupo() {
		NotificacaoReservaService service = criarService(5, 50);
		Notificacao telegram = criarNotificacao(1L, usuario, EventoNotificacao.ALERTA_PROXIMO);
		telegram.setCanal(CanalNotificacao.TELEGRAM);
		prepararPrimeira(telegram);
		when(notificacaoRepository.findAgrupaveisDoGrupoParaProcessamento(
				any(), any(), any(), anyCollection(), eq(7L),
				eq(CanalNotificacao.TELEGRAM), eq(1L), any())).thenReturn(List.of());

		LoteNotificacao lote = service.reservarProximoLote().orElseThrow();

		assertEquals(CanalNotificacao.TELEGRAM, lote.canal());
	}

	@Test
	void dezAlertasTelegramDevemReservarOitoEDeixarDoisPendentes() {
		NotificacaoReservaService service = criarService(5, 50);
		List<Notificacao> notificacoes = criarNotificacoesAlerta(10, usuario, 1L);
		notificacoes.forEach(notificacao -> {
			notificacao.setCanal(CanalNotificacao.TELEGRAM);
			notificacao.setDestino("12345");
			adicionarDadosAlerta(notificacao, "Item " + notificacao.getId());
		});
		prepararPrimeira(notificacoes.getFirst());
		when(notificacaoRepository.findAgrupaveisDoGrupoParaProcessamento(
				any(), any(), any(), anyCollection(), any(), any(), any(), any()))
				.thenReturn(notificacoes.subList(1, 8));

		LoteNotificacao lote = service.reservarProximoLote().orElseThrow();

		assertEquals(8, lote.notificacoes().size());
		assertEquals(StatusNotificacao.PENDENTE, notificacoes.get(8).getStatus());
		assertEquals(StatusNotificacao.PENDENTE, notificacoes.get(9).getStatus());
	}

	@Test
	void notificacaoQueNaoCabeDevePermanecerPendenteParaOutroLote() {
		FormatadorMensagemTelegram formatador = new FormatadorMensagemTelegram();
		List<Notificacao> notificacoes = criarNotificacoesAlerta(2, usuario, 1L);
		notificacoes.forEach(notificacao -> {
			notificacao.setCanal(CanalNotificacao.TELEGRAM);
			notificacao.setDestino("12345");
			adicionarDadosAlerta(notificacao, "Item preventivo ".repeat(15) + notificacao.getId());
		});
		int tamanhoPrimeira = formatador.formatar(List.of(notificacoes.getFirst())).length();
		NotificacaoReservaService service = new NotificacaoReservaService(
				notificacaoRepository, usuarioRepository, new AgrupadorNotificacoes(), formatador,
				clock, 5, 50, 8, tamanhoPrimeira);
		prepararPrimeira(notificacoes.getFirst());
		when(notificacaoRepository.findAgrupaveisDoGrupoParaProcessamento(
				any(), any(), any(), anyCollection(), any(), any(), any(), any()))
				.thenReturn(List.of(notificacoes.get(1)));

		LoteNotificacao lote = service.reservarProximoLote().orElseThrow();

		assertEquals(1, lote.notificacoes().size());
		assertEquals(StatusNotificacao.PENDENTE, notificacoes.get(1).getStatus());
	}

	private void prepararPrimeira(Notificacao primeira) {
		when(notificacaoRepository.findPrimeiraElegivelParaProcessamento(
				eq(StatusNotificacao.PENDENTE), any(), any(), anyCollection(), any()))
				.thenReturn(List.of(primeira));
		when(usuarioRepository.findByIdParaAtualizacao(usuario.getId())).thenReturn(Optional.of(usuario));
		when(notificacaoRepository.findPrimeiraElegivelDoUsuarioParaProcessamento(
				eq(StatusNotificacao.PENDENTE), any(), any(), anyCollection(),
				eq(usuario.getId()), any())).thenReturn(List.of(primeira));
	}

	private NotificacaoReservaService criarService(long janelaSegundos, int maxAlertas) {
		return new NotificacaoReservaService(
				notificacaoRepository,
				usuarioRepository,
				new AgrupadorNotificacoes(),
				new FormatadorMensagemTelegram(),
				clock,
				janelaSegundos,
				maxAlertas,
				8,
				3800);
	}

	private List<Notificacao> criarNotificacoesAlerta(
			int quantidade,
			Usuario destinatario,
			long primeiroId) {
		List<Notificacao> notificacoes = new ArrayList<>();
		for (int indice = 0; indice < quantidade; indice++) {
			notificacoes.add(criarNotificacao(
					primeiroId + indice,
					destinatario,
					indice % 2 == 0
							? EventoNotificacao.ALERTA_PROXIMO
							: EventoNotificacao.ALERTA_VENCIDO));
		}
		return notificacoes;
	}

	private Notificacao criarNotificacao(Long id, Usuario destinatario, EventoNotificacao evento) {
		Notificacao notificacao = new Notificacao();
		notificacao.setId(id);
		notificacao.setUsuarioDestinatario(destinatario);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setEvento(evento);
		notificacao.setStatus(StatusNotificacao.PENDENTE);
		notificacao.setTentativas(0);
		notificacao.setDataCriacao(LocalDateTime.of(2026, 11, 19, 19, 59, 50));
		return notificacao;
	}

	private Usuario criarUsuario(Long id) {
		Usuario novoUsuario = new Usuario();
		novoUsuario.setId(id);
		novoUsuario.setNome("Usuário " + id);
		novoUsuario.setEmail("usuario" + id + "@email.com");
		return novoUsuario;
	}

	private void adicionarDadosAlerta(Notificacao notificacao, String nomeItem) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(10L);
		veiculo.setMarca("Volkswagen");
		veiculo.setModelo("Polo");
		veiculo.setPlaca("ABC1D23");
		veiculo.setQuilometragemAtual(72500);
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem(nomeItem);
		item.setQuilometragemLimite(75000);
		Alerta alerta = new Alerta();
		alerta.setItemOrigem(item);
		alerta.setMotivo(MotivoAlerta.QUILOMETRAGEM);
		notificacao.setAlerta(alerta);
	}
}
