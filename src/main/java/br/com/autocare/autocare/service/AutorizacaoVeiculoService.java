package br.com.autocare.autocare.service;

import org.springframework.stereotype.Service;

import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AcessoNegadoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;

@Service
public class AutorizacaoVeiculoService {

	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	public AutorizacaoVeiculoService(PropriedadeVeiculoRepository propriedadeVeiculoRepository) {
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
	}

	public PropriedadeVeiculo validarProprietarioAtual(Long veiculoId, Usuario usuario) {
		if (usuario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}

		PropriedadeVeiculo propriedadeAtual = buscarPropriedadeAtual(veiculoId);

		if (!propriedadeAtual.getUsuario().getId().equals(usuario.getId())) {
			throw new AcessoNegadoException();
		}

		return propriedadeAtual;
	}

	public PropriedadeVeiculo buscarPropriedadeAtual(Long veiculoId) {
		return propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculoId)
				.orElseThrow(AcessoNegadoException::new);
	}
}
