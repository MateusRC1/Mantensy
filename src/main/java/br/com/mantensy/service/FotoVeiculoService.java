package br.com.mantensy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.exception.FotoVeiculoNaoEncontradaException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.VeiculoRepository;
import br.com.mantensy.service.ArmazenamentoFotoVeiculo.ConteudoFotoVeiculo;

@Service
public class FotoVeiculoService {

	private static final Logger LOGGER = LoggerFactory.getLogger(FotoVeiculoService.class);

	private final VeiculoRepository veiculoRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;
	private final ArmazenamentoFotoVeiculo armazenamentoFotoVeiculo;

	public FotoVeiculoService(
			VeiculoRepository veiculoRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService,
			ArmazenamentoFotoVeiculo armazenamentoFotoVeiculo) {
		this.veiculoRepository = veiculoRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
		this.armazenamentoFotoVeiculo = armazenamentoFotoVeiculo;
	}

	@Transactional
	public void adicionarOuSubstituir(Long veiculoId, MultipartFile foto) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		Veiculo veiculo = buscarParaAtualizacao(veiculoId);
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, usuario);

		String arquivoAnterior = veiculo.getFotoArquivo();
		String arquivoNovo = armazenamentoFotoVeiculo.armazenar(foto);
		boolean sincronizacaoRegistrada = registrarSincronizacaoSubstituicao(
				veiculoId, arquivoNovo, arquivoAnterior);

		try {
			veiculo.setFotoArquivo(arquivoNovo);
			veiculoRepository.saveAndFlush(veiculo);
			if (!sincronizacaoRegistrada) {
				removerSemInterromper(veiculoId, arquivoAnterior);
			}
		}
		catch (RuntimeException exception) {
			if (!sincronizacaoRegistrada) {
				removerSemInterromper(veiculoId, arquivoNovo);
			}
			throw exception;
		}
	}

	@Transactional
	public ConteudoFotoVeiculo consultar(Long veiculoId) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		Veiculo veiculo = buscarParaAtualizacao(veiculoId);
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, usuario);

		if (veiculo.getFotoArquivo() == null) {
			throw new FotoVeiculoNaoEncontradaException();
		}
		return armazenamentoFotoVeiculo.carregar(veiculo.getFotoArquivo());
	}

	@Transactional
	public void remover(Long veiculoId) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		Veiculo veiculo = buscarParaAtualizacao(veiculoId);
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, usuario);

		String arquivoAnterior = veiculo.getFotoArquivo();
		if (arquivoAnterior == null) {
			return;
		}

		boolean sincronizacaoRegistrada = registrarRemocaoAposCommit(veiculoId, arquivoAnterior);
		veiculo.setFotoArquivo(null);
		veiculoRepository.saveAndFlush(veiculo);
		if (!sincronizacaoRegistrada) {
			removerSemInterromper(veiculoId, arquivoAnterior);
		}
	}

	private Veiculo buscarParaAtualizacao(Long veiculoId) {
		return veiculoRepository.findByIdParaAtualizacao(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
	}

	private boolean registrarSincronizacaoSubstituicao(
			Long veiculoId,
			String arquivoNovo,
			String arquivoAnterior) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			return false;
		}

		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				removerSemInterromper(veiculoId, arquivoAnterior);
			}

			@Override
			public void afterCompletion(int status) {
				if (status != TransactionSynchronization.STATUS_COMMITTED) {
					removerSemInterromper(veiculoId, arquivoNovo);
				}
			}
		});
		return true;
	}

	private boolean registrarRemocaoAposCommit(Long veiculoId, String arquivoAnterior) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			return false;
		}

		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				removerSemInterromper(veiculoId, arquivoAnterior);
			}
		});
		return true;
	}

	private void removerSemInterromper(Long veiculoId, String nomeArquivo) {
		if (nomeArquivo == null) {
			return;
		}
		try {
			armazenamentoFotoVeiculo.remover(nomeArquivo);
		}
		catch (RuntimeException exception) {
			LOGGER.warn("Não foi possível remover um arquivo de foto obsoleto do veículo {}.", veiculoId);
		}
	}
}
