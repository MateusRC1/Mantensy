package br.com.mantensy.exception;

public class AlertaNaoPertenceAoVeiculoException extends RuntimeException {

	public AlertaNaoPertenceAoVeiculoException(Long alertaId, Long veiculoId) {
		super("O alerta de id " + alertaId + " não pertence ao veículo de id " + veiculoId);
	}
}
