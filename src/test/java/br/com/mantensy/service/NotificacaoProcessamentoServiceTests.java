package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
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
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.repository.NotificacaoRepository;

@ExtendWith(MockitoExtension.class)
class NotificacaoProcessamentoServiceTests {

	@Mock
	private NotificacaoRepository notificacaoRepository;
	@Mock
	private CalculadoraRetryNotificacao calculadoraRetry;
	@Mock
	private NotificacaoReservaService reservaService;

	private NotificacaoProcessamentoService service;
	private Usuario usuario;

	@BeforeEach
	void configurar() {
		Clock clock = Clock.fixed(Instant.parse("2026-11-19T20:00:00Z"), ZoneOffset.UTC);
		service = new NotificacaoProcessamentoService(
				notificacaoRepository,
				calculadoraRetry,
				reservaService,
				clock,
				10,
				5,
				300_000);
		usuario = new Usuario();
		usuario.setId(7L);
	}

	@Test
	void deveColetarLotesReservadosEmTransacoesIndependentes() {
		LoteNotificacao primeiro = criarLote(1L);
		LoteNotificacao segundo = criarLote(2L);
		when(reservaService.reservarProximoLote())
				.thenReturn(Optional.of(primeiro), Optional.of(segundo), Optional.empty());

		assertEquals(List.of(primeiro, segundo), service.reservarLotes());
	}

	@Test
	void oitoAlertasComLimiteTresDevemSerEntreguesEmLotesTresTresDois() {
		LoteNotificacao primeiro = criarLote(1L, 3);
		LoteNotificacao segundo = criarLote(4L, 3);
		LoteNotificacao terceiro = criarLote(7L, 2);
		when(reservaService.reservarProximoLote()).thenReturn(
				Optional.of(primeiro),
				Optional.of(segundo),
				Optional.of(terceiro),
				Optional.empty());

		List<LoteNotificacao> lotes = service.reservarLotes();

		assertEquals(List.of(3, 3, 2), lotes.stream()
				.map(lote -> lote.notificacoes().size())
				.toList());
		assertEquals(8, lotes.stream()
				.mapToInt(lote -> lote.notificacoes().size())
				.sum());
	}

	@Test
	void deveMarcarTodasComoEnviadasAposSucessoDoLote() {
		List<Notificacao> notificacoes = criarProcessando(3);
		when(notificacaoRepository.findTodasPorIdParaAtualizacao(List.of(1L, 2L, 3L)))
				.thenReturn(notificacoes);

		service.registrarSucesso(List.of(1L, 2L, 3L));

		notificacoes.forEach(notificacao -> {
			assertEquals(StatusNotificacao.ENVIADA, notificacao.getStatus());
			assertNotNull(notificacao.getDataEnvio());
			assertNull(notificacao.getUltimoErro());
		});
	}

	@Test
	void falhaTemporariaDeveColocarTodasNoRetry() {
		List<Notificacao> notificacoes = criarProcessando(3);
		when(notificacaoRepository.findTodasPorIdParaAtualizacao(List.of(1L, 2L, 3L)))
				.thenReturn(notificacoes);
		when(calculadoraRetry.calcularAtraso(1)).thenReturn(Duration.ofMinutes(1));

		service.registrarFalhaTemporaria(List.of(1L, 2L, 3L), "Falha temporária.");

		notificacoes.forEach(notificacao -> {
			assertEquals(StatusNotificacao.PENDENTE, notificacao.getStatus());
			assertEquals(LocalDateTime.of(2026, 11, 19, 20, 1), notificacao.getDataProximaTentativa());
		});
	}

	@Test
	void deveMarcarIndividualmenteQuemAtingiuLimiteDeTentativas() {
		Notificacao noLimite = criarProcessando(1).getFirst();
		noLimite.setTentativas(5);
		Notificacao comRetry = criarNotificacao(2L);
		comRetry.setStatus(StatusNotificacao.PROCESSANDO);
		comRetry.setTentativas(2);
		when(notificacaoRepository.findTodasPorIdParaAtualizacao(List.of(1L, 2L)))
				.thenReturn(List.of(noLimite, comRetry));
		when(calculadoraRetry.calcularAtraso(2)).thenReturn(Duration.ofMinutes(5));

		service.registrarFalhaTemporaria(List.of(1L, 2L), "Falha temporária.");

		assertEquals(StatusNotificacao.FALHA, noLimite.getStatus());
		assertNull(noLimite.getDataProximaTentativa());
		assertEquals(StatusNotificacao.PENDENTE, comRetry.getStatus());
		assertNotNull(comRetry.getDataProximaTentativa());
	}

	private LoteNotificacao criarLote(Long id) {
		return criarLote(id, 1);
	}

	private LoteNotificacao criarLote(Long primeiroId, int quantidade) {
		List<Notificacao> notificacoes = new ArrayList<>();
		for (long indice = 0; indice < quantidade; indice++) {
			notificacoes.add(criarNotificacao(primeiroId + indice));
		}
		return new LoteNotificacao(usuario, CanalNotificacao.EMAIL, notificacoes);
	}

	private List<Notificacao> criarProcessando(int quantidade) {
		List<Notificacao> notificacoes = new ArrayList<>();
		for (long id = 1; id <= quantidade; id++) {
			Notificacao notificacao = criarNotificacao(id);
			notificacao.setStatus(StatusNotificacao.PROCESSANDO);
			notificacao.setTentativas(1);
			notificacoes.add(notificacao);
		}
		return notificacoes;
	}

	private Notificacao criarNotificacao(Long id) {
		Notificacao notificacao = new Notificacao();
		notificacao.setId(id);
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setEvento(EventoNotificacao.ALERTA_PROXIMO);
		notificacao.setStatus(StatusNotificacao.PENDENTE);
		notificacao.setTentativas(0);
		return notificacao;
	}
}
