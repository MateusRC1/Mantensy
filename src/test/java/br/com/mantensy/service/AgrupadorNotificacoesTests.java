package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;

class AgrupadorNotificacoesTests {

	private final AgrupadorNotificacoes agrupador = new AgrupadorNotificacoes();

	@Test
	void deveCriarLoteComMesmoDestinatarioECanal() {
		Usuario usuario = criarUsuario(1L);
		Notificacao proxima = criarNotificacao(usuario, EventoNotificacao.ALERTA_PROXIMO);
		Notificacao vencida = criarNotificacao(usuario, EventoNotificacao.ALERTA_VENCIDO);

		LoteNotificacao lote = agrupador.criarLote(List.of(proxima, vencida));

		assertEquals(usuario, lote.usuarioDestinatario());
		assertEquals(CanalNotificacao.EMAIL, lote.canal());
		assertEquals(List.of(proxima, vencida), lote.notificacoes());
	}

	@Test
	void naoDeveAgruparConfirmacoes() {
		Usuario usuario = criarUsuario(1L);
		Notificacao primeira = criarNotificacao(usuario, EventoNotificacao.CONFIRMACAO_CADASTRO);
		Notificacao segunda = criarNotificacao(usuario, EventoNotificacao.CONFIRMACAO_CADASTRO);

		assertThrows(
				IllegalArgumentException.class,
				() -> agrupador.criarLote(List.of(primeira, segunda)));
	}

	@Test
	void naoDeveAgruparUsuariosOuCanaisDiferentes() {
		Notificacao email = criarNotificacao(criarUsuario(1L), EventoNotificacao.ALERTA_PROXIMO);
		Notificacao outroUsuario = criarNotificacao(criarUsuario(2L), EventoNotificacao.ALERTA_PROXIMO);
		Notificacao telegram = criarNotificacao(criarUsuario(1L), EventoNotificacao.ALERTA_PROXIMO);
		telegram.setCanal(CanalNotificacao.TELEGRAM);

		assertThrows(
				IllegalArgumentException.class,
				() -> agrupador.criarLote(List.of(email, outroUsuario)));
		assertThrows(
				IllegalArgumentException.class,
				() -> agrupador.criarLote(List.of(email, telegram)));
	}

	private Notificacao criarNotificacao(Usuario usuario, EventoNotificacao evento) {
		Notificacao notificacao = new Notificacao();
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setCanal(CanalNotificacao.EMAIL);
		notificacao.setEvento(evento);
		return notificacao;
	}

	private Usuario criarUsuario(Long id) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		return usuario;
	}
}
