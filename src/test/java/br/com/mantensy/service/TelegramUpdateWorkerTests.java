package br.com.mantensy.service;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.mantensy.exception.FalhaTelegramException;
import br.com.mantensy.exception.FalhaTelegramException.Tipo;

@ExtendWith(MockitoExtension.class)
class TelegramUpdateWorkerTests {

	@Mock
	private TelegramClient client;
	@Mock
	private TelegramComandoService comandoService;
	@Mock
	private EstadoPollingTelegramService estadoService;

	@Test
	void usaOffsetPersistidoEAvancaDepoisDoTratamento() {
		TelegramUpdate update = new TelegramUpdate(42L, null);
		when(estadoService.proximoOffset()).thenReturn(42L);
		when(client.buscarAtualizacoes(42L, 25, 50)).thenReturn(List.of(update));
		TelegramUpdateWorker worker = new TelegramUpdateWorker(client, comandoService, estadoService, 25, 50);

		worker.consultarAtualizacoes();

		verify(comandoService).tratar(update);
		verify(estadoService).avancarAte(42L);
	}

	@Test
	void falhaTemporariaNaoAvancaOffsetNemDerrubaWorker() {
		when(estadoService.proximoOffset()).thenReturn(10L);
		when(client.buscarAtualizacoes(10L, 25, 50))
				.thenThrow(new FalhaTelegramException(Tipo.TEMPORARIA, "sanitizada"));
		TelegramUpdateWorker worker = new TelegramUpdateWorker(client, comandoService, estadoService, 25, 50);

		worker.consultarAtualizacoes();

		verify(estadoService, never()).avancarAte(org.mockito.ArgumentMatchers.anyLong());
	}
}
