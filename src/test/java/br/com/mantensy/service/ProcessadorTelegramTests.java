package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.IntegracaoTelegram;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.MotivoAlerta;
import br.com.mantensy.exception.FalhaPermanenteNotificacaoException;
import br.com.mantensy.exception.FalhaTelegramException;

@ExtendWith(MockitoExtension.class)
class ProcessadorTelegramTests {

	@Mock
	private TelegramClient telegramClient;
	@Mock
	private IntegracaoTelegramService integracaoService;

	@Test
	void enviaUmaMensagemPorLoteComVencidosAntesDosProximosEDoisVeiculos() {
		Usuario usuario = usuario();
		List<Notificacao> notificacoes = List.of(
				notificacao(1L, usuario, veiculo(10L, "Volkswagen", "Polo", "ABC1D23"),
						EventoNotificacao.ALERTA_PROXIMO, "Pastilha de freio"),
				notificacao(2L, usuario, veiculo(10L, "Volkswagen", "Polo", "ABC1D23"),
						EventoNotificacao.ALERTA_VENCIDO, "Óleo 5W-30 Sintético"),
				notificacao(3L, usuario, veiculo(20L, "Chevrolet", "Onix", "DEF2G34"),
						EventoNotificacao.ALERTA_VENCIDO, "Filtro de óleo"));
		IntegracaoTelegram integracao = new IntegracaoTelegram();
		integracao.setUsuario(usuario);
		integracao.setChatId("12345");
		integracao.setAtivo(true);
		when(integracaoService.buscarAtivaDoUsuario(1L)).thenReturn(Optional.of(integracao));
		ProcessadorTelegram processador = new ProcessadorTelegram(
				telegramClient, integracaoService, new FormatadorMensagemTelegram(), 3800);

		processador.processar(new LoteNotificacao(usuario, CanalNotificacao.TELEGRAM, notificacoes));

		ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
		verify(telegramClient, times(1)).enviarMensagem(org.mockito.ArgumentMatchers.eq("12345"), texto.capture());
		assertTrue(texto.getValue().length() <= 3800);
		assertTrue(texto.getValue().contains("Volkswagen Polo"));
		assertTrue(texto.getValue().contains("Chevrolet Onix"));
		assertTrue(texto.getValue().indexOf("MANUTENÇÕES VENCIDAS")
				< texto.getValue().indexOf("MANUTENÇÕES PRÓXIMAS"));
	}

	@Test
	void destinoInvalidoDesativaIntegracaoEFalhaDefinitivamente() {
		Usuario usuario = usuario();
		List<Notificacao> notificacoes = List.of(notificacao(
				1L, usuario, veiculo(10L, "Volkswagen", "Polo", "ABC1D23"),
				EventoNotificacao.ALERTA_VENCIDO, "Óleo"));
		IntegracaoTelegram integracao = new IntegracaoTelegram();
		integracao.setUsuario(usuario);
		integracao.setChatId("12345");
		integracao.setAtivo(true);
		when(integracaoService.buscarAtivaDoUsuario(1L)).thenReturn(Optional.of(integracao));
		doThrow(new FalhaTelegramException(
				FalhaTelegramException.Tipo.DESTINO_INVALIDO, "sanitizada"))
				.when(telegramClient).enviarMensagem(
						org.mockito.ArgumentMatchers.eq("12345"),
						org.mockito.ArgumentMatchers.anyString());
		ProcessadorTelegram processador = new ProcessadorTelegram(
				telegramClient, integracaoService, new FormatadorMensagemTelegram(), 3800);

		assertThrows(FalhaPermanenteNotificacaoException.class,
				() -> processador.processar(new LoteNotificacao(
						usuario, CanalNotificacao.TELEGRAM, notificacoes)));
		verify(integracaoService).desativarDestinoInvalido(1L, "12345");
	}

	private Notificacao notificacao(
			Long id,
			Usuario usuario,
			Veiculo veiculo,
			EventoNotificacao evento,
			String nomeItem) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem(nomeItem);
		item.setQuilometragemLimite(70000);
		item.setDataLimite(LocalDate.of(2026, 11, 10));
		Alerta alerta = new Alerta();
		alerta.setItemOrigem(item);
		alerta.setMotivo(MotivoAlerta.AMBOS);
		Notificacao notificacao = new Notificacao();
		notificacao.setId(id);
		notificacao.setUsuarioDestinatario(usuario);
		notificacao.setCanal(CanalNotificacao.TELEGRAM);
		notificacao.setEvento(evento);
		notificacao.setAlerta(alerta);
		notificacao.setDestino("12345");
		return notificacao;
	}

	private Usuario usuario() {
		Usuario usuario = new Usuario();
		usuario.setId(1L);
		return usuario;
	}

	private Veiculo veiculo(Long id, String marca, String modelo, String placa) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setMarca(marca);
		veiculo.setModelo(modelo);
		veiculo.setPlaca(placa);
		veiculo.setQuilometragemAtual(72500);
		return veiculo;
	}
}
