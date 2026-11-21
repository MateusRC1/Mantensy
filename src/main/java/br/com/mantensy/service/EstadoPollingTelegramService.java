package br.com.mantensy.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.entity.EstadoPollingTelegram;
import br.com.mantensy.repository.EstadoPollingTelegramRepository;

@Service
public class EstadoPollingTelegramService {

	private static final long ID_ESTADO = 1L;
	private final EstadoPollingTelegramRepository repository;

	public EstadoPollingTelegramService(EstadoPollingTelegramRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public long proximoOffset() {
		return repository.findById(ID_ESTADO)
				.map(EstadoPollingTelegram::getUltimoUpdateId)
				.orElse(-1L) + 1L;
	}

	@Transactional
	public void avancarAte(long updateId) {
		EstadoPollingTelegram estado = repository.findByIdParaAtualizacao(ID_ESTADO)
				.orElseGet(() -> {
					EstadoPollingTelegram novo = new EstadoPollingTelegram();
					novo.setId(ID_ESTADO);
					novo.setUltimoUpdateId(-1L);
					return novo;
				});
		if (updateId > estado.getUltimoUpdateId()) {
			estado.setUltimoUpdateId(updateId);
			repository.save(estado);
		}
	}
}
