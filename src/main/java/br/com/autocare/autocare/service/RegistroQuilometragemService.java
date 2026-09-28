package br.com.autocare.autocare.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.AtualizacaoQuilometragemRequest;
import br.com.autocare.autocare.dto.RegistroQuilometragemResponse;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.RegistroQuilometragem;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.OrigemQuilometragem;
import br.com.autocare.autocare.enums.TipoRegistro;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.QuilometragemInvalidaException;
import br.com.autocare.autocare.exception.UsuarioNaoEhProprietarioException;
import br.com.autocare.autocare.exception.UsuarioNaoEncontradoException;
import br.com.autocare.autocare.exception.UsuarioNaoPodeRegistrarNoVeiculoException;
import br.com.autocare.autocare.exception.VeiculoNaoEncontradoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.RegistroQuilometragemRepository;
import br.com.autocare.autocare.repository.UsuarioRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@Service
public class RegistroQuilometragemService {

	private final RegistroQuilometragemRepository registroQuilometragemRepository;
	private final VeiculoRepository veiculoRepository;
	private final UsuarioRepository usuarioRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final AlertaService alertaService;

	public RegistroQuilometragemService(RegistroQuilometragemRepository registroQuilometragemRepository,
			VeiculoRepository veiculoRepository,
			UsuarioRepository usuarioRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			AlertaService alertaService) {
		this.registroQuilometragemRepository = registroQuilometragemRepository;
		this.veiculoRepository = veiculoRepository;
		this.usuarioRepository = usuarioRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.alertaService = alertaService;
	}

	@Transactional
	public RegistroQuilometragemResponse atualizarManualmente(
			Long veiculoId,
			AtualizacaoQuilometragemRequest request) {
		Veiculo veiculo = buscarVeiculo(veiculoId);
		Usuario proprietario = usuarioRepository.findById(request.getProprietarioId())
				.orElseThrow(() -> new UsuarioNaoEncontradoException(request.getProprietarioId()));

		validarProprietarioAtual(veiculo, proprietario);

		RegistroQuilometragem novoRegistro = atualizarQuilometragem(
				veiculo,
				request.getQuilometragem(),
				OrigemQuilometragem.ATUALIZACAO_MANUAL);

		if (novoRegistro != null) {
			alertaService.processarAlertasDoVeiculo(veiculoId);
			return converterParaResponse(novoRegistro);
		}

		return registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculoId).stream()
				.findFirst()
				.map(this::converterParaResponse)
				.orElse(null);
	}

	public List<RegistroQuilometragemResponse> listarPorVeiculo(Long veiculoId) {
		buscarVeiculo(veiculoId);

		return registroQuilometragemRepository.findByVeiculoIdOrderByDataRegistroDesc(veiculoId).stream()
				.map(this::converterParaResponse)
				.toList();
	}

	@Transactional
	public void registrarInicial(Veiculo veiculo) {
		criarRegistro(
				veiculo,
				veiculo.getQuilometragemAtual(),
				OrigemQuilometragem.ATUALIZACAO_MANUAL);
	}

	@Transactional
	public void atualizarPorRegistro(Veiculo veiculo, Integer quilometragem, TipoRegistro tipoRegistro) {
		atualizarQuilometragem(veiculo, quilometragem, mapearOrigem(tipoRegistro));
	}

	private RegistroQuilometragem atualizarQuilometragem(
			Veiculo veiculo,
			Integer novaQuilometragem,
			OrigemQuilometragem origem) {
		if (novaQuilometragem < veiculo.getQuilometragemAtual()) {
			throw new QuilometragemInvalidaException();
		}

		if (novaQuilometragem.equals(veiculo.getQuilometragemAtual())) {
			return null;
		}

		veiculo.setQuilometragemAtual(novaQuilometragem);
		veiculoRepository.save(veiculo);

		return criarRegistro(veiculo, novaQuilometragem, origem);
	}

	private RegistroQuilometragem criarRegistro(
			Veiculo veiculo,
			Integer quilometragem,
			OrigemQuilometragem origem) {
		RegistroQuilometragem registro = new RegistroQuilometragem();
		registro.setVeiculo(veiculo);
		registro.setQuilometragem(quilometragem);
		registro.setDataRegistro(LocalDateTime.now());
		registro.setOrigem(origem);

		return registroQuilometragemRepository.save(registro);
	}

	private Veiculo buscarVeiculo(Long veiculoId) {
		return veiculoRepository.findById(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
	}

	private void validarProprietarioAtual(Veiculo veiculo, Usuario proprietario) {
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new UsuarioNaoEhProprietarioException(proprietario.getId());
		}

		PropriedadeVeiculo propriedadeAtual = propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(veiculo.getId())
				.orElseThrow(() -> new UsuarioNaoPodeRegistrarNoVeiculoException(
						proprietario.getId(),
						veiculo.getId()));

		if (!propriedadeAtual.getUsuario().getId().equals(proprietario.getId())) {
			throw new UsuarioNaoPodeRegistrarNoVeiculoException(
					proprietario.getId(),
					veiculo.getId());
		}
	}

	private OrigemQuilometragem mapearOrigem(TipoRegistro tipoRegistro) {
		return switch (tipoRegistro) {
			case ABASTECIMENTO -> OrigemQuilometragem.ABASTECIMENTO;
			case TROCA_OLEO -> OrigemQuilometragem.TROCA_OLEO;
			case MANUTENCAO -> OrigemQuilometragem.MANUTENCAO;
		};
	}

	private RegistroQuilometragemResponse converterParaResponse(RegistroQuilometragem registro) {
		return new RegistroQuilometragemResponse(
				registro.getId(),
				registro.getVeiculo().getId(),
				registro.getQuilometragem(),
				registro.getDataRegistro(),
				registro.getOrigem());
	}
}
