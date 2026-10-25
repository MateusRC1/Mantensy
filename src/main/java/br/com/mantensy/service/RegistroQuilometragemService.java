package br.com.mantensy.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.AtualizacaoQuilometragemRequest;
import br.com.mantensy.dto.RegistroQuilometragemResponse;
import br.com.mantensy.entity.RegistroQuilometragem;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.OrigemQuilometragem;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.exception.QuilometragemInvalidaException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.RegistroQuilometragemRepository;
import br.com.mantensy.repository.VeiculoRepository;

@Service
public class RegistroQuilometragemService {

	private final RegistroQuilometragemRepository registroQuilometragemRepository;
	private final VeiculoRepository veiculoRepository;
	private final AlertaService alertaService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;

	public RegistroQuilometragemService(RegistroQuilometragemRepository registroQuilometragemRepository,
			VeiculoRepository veiculoRepository,
			AlertaService alertaService,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService) {
		this.registroQuilometragemRepository = registroQuilometragemRepository;
		this.veiculoRepository = veiculoRepository;
		this.alertaService = alertaService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
	}

	@Transactional
	public RegistroQuilometragemResponse atualizarManualmente(
			Long veiculoId,
			AtualizacaoQuilometragemRequest request) {
		Veiculo veiculo = buscarVeiculoParaAtualizacao(veiculoId);
		Usuario proprietario = usuarioAutenticadoService.getUsuario();

		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, proprietario);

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
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, proprietario);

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
		validarQuilometragem(veiculo, novaQuilometragem);

		if (novaQuilometragem.equals(veiculo.getQuilometragemAtual())) {
			return null;
		}

		veiculo.setQuilometragemAtual(novaQuilometragem);
		veiculoRepository.save(veiculo);

		return criarRegistro(veiculo, novaQuilometragem, origem);
	}

	public void validarQuilometragem(Veiculo veiculo, Integer novaQuilometragem) {
		if (novaQuilometragem < veiculo.getQuilometragemAtual()) {
			throw new QuilometragemInvalidaException();
		}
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

	private Veiculo buscarVeiculoParaAtualizacao(Long veiculoId) {
		return veiculoRepository.findByIdParaAtualizacao(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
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
