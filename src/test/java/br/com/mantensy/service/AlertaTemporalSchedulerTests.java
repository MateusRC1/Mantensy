package br.com.mantensy.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AlertaTemporalSchedulerTests {

	@Mock
	private AlertaService alertaService;

	@Test
	void deveDelegarProcessamentoTemporalSemEsperarTempoReal() {
		when(alertaService.processarAlertasTemporais())
				.thenReturn(new AlertaService.ResultadoProcessamentoTemporal(3, 2));

		new AlertaTemporalScheduler(alertaService).processar();

		verify(alertaService).processarAlertasTemporais();
	}
}
