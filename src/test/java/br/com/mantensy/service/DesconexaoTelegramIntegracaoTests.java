package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class DesconexaoTelegramIntegracaoTests {

	@Autowired
	private IntegracaoTelegramService integracaoTelegramService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private NotificacaoRepository notificacaoRepository;

	@Autowired
	private EntityManager entityManager;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Test
	void devePersistirCancelamentoSomenteDasPendenciasTelegram() {
		Usuario usuario = novoUsuarioVinculado();
		usuario = usuarioRepository.saveAndFlush(usuario);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);

		notificacaoRepository.save(criarNotificacao(
				usuario, "telegram-pendente", CanalNotificacao.TELEGRAM, StatusNotificacao.PENDENTE));
		notificacaoRepository.save(criarNotificacao(
				usuario, "email-pendente", CanalNotificacao.EMAIL, StatusNotificacao.PENDENTE));
		notificacaoRepository.save(criarNotificacao(
				usuario, "telegram-enviada", CanalNotificacao.TELEGRAM, StatusNotificacao.ENVIADA));
		notificacaoRepository.flush();

		integracaoTelegramService.desconectarUsuarioAutenticado();
		entityManager.flush();
		entityManager.clear();

		Map<String, Notificacao> notificacoes = notificacaoRepository
				.findByUsuarioDestinatarioId(usuario.getId()).stream()
				.collect(Collectors.toMap(Notificacao::getChaveIdempotencia, Function.identity()));
		assertEquals(StatusNotificacao.CANCELADA, notificacoes.get("telegram-pendente").getStatus());
		assertEquals(StatusNotificacao.PENDENTE, notificacoes.get("email-pendente").getStatus());
		assertEquals(StatusNotificacao.ENVIADA, notificacoes.get("telegram-enviada").getStatus());

		Usuario desconectado = usuarioRepository.findById(usuario.getId()).orElseThrow();
		assertNull(desconectado.getTelegramChatId());
		assertNotNull(desconectado.getTelegramDataDesvinculo());
	}

	private Usuario novoUsuarioVinculado() {
		Usuario usuario = new Usuario();
		usuario.setNome("Proprietário Telegram");
		usuario.setEmail("telegram-" + UUID.randomUUID() + "@teste.local");
		usuario.setSenhaHash("hash-de-teste");
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(true);
		usuario.setTelegramChatId("9988776655");
		usuario.setTelegramDataVinculo(LocalDateTime.now().minusDays(1));
		return usuario;
	}

	private Notificacao criarNotificacao(
			Usuario usuario,
			String chave,
			CanalNotificacao canal,
			StatusNotificacao status) {
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setEvento(EventoNotificacao.ALERTA_PROXIMO);
		notificacao.setCanal(canal);
		notificacao.setStatus(status);
		notificacao.setDataCriacao(LocalDateTime.now());
		notificacao.setTentativas(0);
		notificacao.setChaveIdempotencia(chave);
		return notificacao;
	}
}
