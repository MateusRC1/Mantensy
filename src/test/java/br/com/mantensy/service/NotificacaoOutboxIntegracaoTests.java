package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;

@SpringBootTest
class NotificacaoOutboxIntegracaoTests {

	@Autowired
	private NotificacaoRepository notificacaoRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private NotificacaoProcessamentoService processamentoService;

	@BeforeEach
	void limparNotificacoes() {
		notificacaoRepository.deleteAll();
	}

	@Test
	void deveImpedirChaveIdempotenteDuplicadaNoBanco() {
		Usuario usuario = persistirUsuario();
		notificacaoRepository.saveAndFlush(criarNotificacao(usuario, "CHAVE-UNICA"));

		assertThrows(
				DataIntegrityViolationException.class,
				() -> notificacaoRepository.saveAndFlush(criarNotificacao(usuario, "CHAVE-UNICA")));
	}

	@Test
	void duasReservasConcorrentesDevemObterNotificacaoUmaUnicaVez() throws Exception {
		Usuario usuario = persistirUsuario();
		Notificacao notificacao = notificacaoRepository.saveAndFlush(
				criarNotificacao(usuario, "CONCORRENCIA-" + UUID.randomUUID()));
		CountDownLatch inicio = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<List<LoteNotificacao>> primeiro = executor.submit(() -> reservarAposSinal(inicio));
			Future<List<LoteNotificacao>> segundo = executor.submit(() -> reservarAposSinal(inicio));
			inicio.countDown();

			long quantidadeReservada = contarNotificacoes(primeiro.get(10, TimeUnit.SECONDS))
					+ contarNotificacoes(segundo.get(10, TimeUnit.SECONDS));

			assertEquals(1, quantidadeReservada);
			assertEquals(
					StatusNotificacao.PROCESSANDO,
					notificacaoRepository.findById(notificacao.getId()).orElseThrow().getStatus());
		}
		finally {
			executor.shutdownNow();
		}
	}

	@Test
	void duasReservasConcorrentesNaoDevemDividirGrupoDoMesmoDestinatario() throws Exception {
		Usuario usuario = persistirUsuario();
		for (int indice = 0; indice < 10; indice++) {
			notificacaoRepository.save(criarNotificacaoAlerta(
					usuario,
					"ALERTA-CONCORRENCIA-" + indice + "-" + UUID.randomUUID(),
					indice % 2 == 0
							? EventoNotificacao.ALERTA_PROXIMO
							: EventoNotificacao.ALERTA_VENCIDO));
		}
		notificacaoRepository.flush();
		CountDownLatch inicio = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<List<LoteNotificacao>> primeiro = executor.submit(() -> reservarAposSinal(inicio));
			Future<List<LoteNotificacao>> segundo = executor.submit(() -> reservarAposSinal(inicio));
			inicio.countDown();

			List<LoteNotificacao> primeirosLotes = primeiro.get(10, TimeUnit.SECONDS);
			List<LoteNotificacao> segundosLotes = segundo.get(10, TimeUnit.SECONDS);
			long quantidadeReservada = contarNotificacoes(primeirosLotes)
					+ contarNotificacoes(segundosLotes);
			long quantidadeLotes = primeirosLotes.size() + segundosLotes.size();

			assertEquals(10, quantidadeReservada);
			assertEquals(1, quantidadeLotes);
		}
		finally {
			executor.shutdownNow();
		}
	}

	@Test
	void deveExecutarProcessadorForaDeTransacaoEFinalizarComoEnviada() {
		Usuario usuario = persistirUsuario();
		Notificacao notificacao = notificacaoRepository.saveAndFlush(
				criarNotificacao(usuario, "SEM-TRANSACAO-" + UUID.randomUUID()));
		AtomicBoolean transacaoAtivaDuranteEnvio = new AtomicBoolean(true);
		ProcessadorNotificacao processador = new ProcessadorNotificacao() {
			@Override
			public boolean suporta(CanalNotificacao canal) {
				return canal == CanalNotificacao.EMAIL;
			}

			@Override
			public void processar(LoteNotificacao ignorado) {
				transacaoAtivaDuranteEnvio.set(TransactionSynchronizationManager.isActualTransactionActive());
			}
		};

		new NotificacaoWorker(processamentoService, List.of(processador)).processarPendentes();

		Notificacao processada = notificacaoRepository.findById(notificacao.getId()).orElseThrow();
		assertFalse(transacaoAtivaDuranteEnvio.get());
		assertEquals(StatusNotificacao.ENVIADA, processada.getStatus());
		assertNotNull(processada.getDataEnvio());
	}

	@Test
	void falhaExternaNaoDeveAlterarUsuarioERetornaNotificacaoParaRetry() {
		Usuario usuario = persistirUsuario();
		Notificacao notificacao = notificacaoRepository.saveAndFlush(
				criarNotificacao(usuario, "FALHA-" + UUID.randomUUID()));
		ProcessadorNotificacao processador = new ProcessadorNotificacao() {
			@Override
			public boolean suporta(CanalNotificacao canal) {
				return canal == CanalNotificacao.EMAIL;
			}

			@Override
			public void processar(LoteNotificacao ignorado) {
				throw new IllegalStateException("SMTP indisponível");
			}
		};

		new NotificacaoWorker(processamentoService, List.of(processador)).processarPendentes();

		Notificacao processada = notificacaoRepository.findById(notificacao.getId()).orElseThrow();
		assertEquals(StatusNotificacao.PENDENTE, processada.getStatus());
		assertNotNull(processada.getDataProximaTentativa());
		assertTrue(usuarioRepository.findById(usuario.getId()).isPresent());
	}

	private List<LoteNotificacao> reservarAposSinal(CountDownLatch inicio) throws InterruptedException {
		inicio.await(5, TimeUnit.SECONDS);
		return processamentoService.reservarLotes();
	}

	private long contarNotificacoes(List<LoteNotificacao> lotes) {
		return lotes.stream().mapToLong(lote -> lote.notificacoes().size()).sum();
	}

	private Usuario persistirUsuario() {
		Usuario usuario = new Usuario();
		usuario.setNome("Usuário Outbox");
		usuario.setEmail("outbox-" + UUID.randomUUID() + "@teste.local");
		usuario.setSenhaHash(passwordEncoder.encode("senha-segura"));
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(false);
		return usuarioRepository.saveAndFlush(usuario);
	}

	private Notificacao criarNotificacao(Usuario usuario, String chave) {
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(EventoNotificacao.CONFIRMACAO_CADASTRO);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setStatus(StatusNotificacao.PENDENTE);
		notificacao.setDataCriacao(LocalDateTime.now());
		notificacao.setTentativas(0);
		notificacao.setChaveIdempotencia(chave);
		return notificacao;
	}

	private Notificacao criarNotificacaoAlerta(
			Usuario usuario,
			String chave,
			EventoNotificacao evento) {
		Notificacao notificacao = criarNotificacao(usuario, chave);
		notificacao.setEvento(evento);
		notificacao.setDataCriacao(LocalDateTime.now().minusSeconds(10));
		return notificacao;
	}
}
