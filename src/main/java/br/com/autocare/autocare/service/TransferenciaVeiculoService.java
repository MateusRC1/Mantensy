package br.com.autocare.autocare.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.TransferenciaVeiculoRequest;
import br.com.autocare.autocare.dto.TransferenciaVeiculoResponse;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.TransferenciaVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.StatusTransferencia;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AcessoNegadoException;
import br.com.autocare.autocare.exception.SenhaInvalidaException;
import br.com.autocare.autocare.exception.TransferenciaNaoEncontradaException;
import br.com.autocare.autocare.exception.TransferenciaNaoEstaPendenteException;
import br.com.autocare.autocare.exception.TransferenciaParaMesmoUsuarioException;
import br.com.autocare.autocare.exception.TransferenciaPendenteJaExisteException;
import br.com.autocare.autocare.exception.UsuarioNaoEhProprietarioException;
import br.com.autocare.autocare.exception.UsuarioNaoEncontradoException;
import br.com.autocare.autocare.exception.VeiculoNaoEncontradoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.TransferenciaVeiculoRepository;
import br.com.autocare.autocare.repository.UsuarioRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@Service
public class TransferenciaVeiculoService {

	private final TransferenciaVeiculoRepository transferenciaVeiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final VeiculoRepository veiculoRepository;
	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;

	public TransferenciaVeiculoService(TransferenciaVeiculoRepository transferenciaVeiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			VeiculoRepository veiculoRepository,
			UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService) {
		this.transferenciaVeiculoRepository = transferenciaVeiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.veiculoRepository = veiculoRepository;
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
	}

	@Transactional
	public TransferenciaVeiculoResponse solicitar(TransferenciaVeiculoRequest request) {
		Veiculo veiculo = veiculoRepository.findById(request.getVeiculoId())
				.orElseThrow(() -> new VeiculoNaoEncontradoException(request.getVeiculoId()));
		Usuario solicitante = usuarioAutenticadoService.getUsuario();
		String emailDestinatario = NormalizadorEmail.normalizar(request.getEmailDestinatario());
		Usuario destinatario = usuarioRepository.findByEmail(emailDestinatario)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(emailDestinatario));

		if (!passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash())) {
			throw new SenhaInvalidaException();
		}

		validarTipoProprietario(solicitante);
		validarTipoProprietario(destinatario);
		autorizacaoVeiculoService.validarProprietarioAtual(veiculo.getId(), solicitante);

		if (solicitante.getId().equals(destinatario.getId())) {
			throw new TransferenciaParaMesmoUsuarioException();
		}

		if (transferenciaVeiculoRepository.existsByVeiculoIdAndStatus(
				veiculo.getId(),
				StatusTransferencia.PENDENTE)) {
			throw new TransferenciaPendenteJaExisteException(veiculo.getId());
		}

		TransferenciaVeiculo transferencia = new TransferenciaVeiculo();
		transferencia.setVeiculo(veiculo);
		transferencia.setSolicitante(solicitante);
		transferencia.setDestinatario(destinatario);
		transferencia.setDataSolicitacao(LocalDateTime.now());
		transferencia.setDataResposta(null);
		transferencia.setStatus(StatusTransferencia.PENDENTE);

		return converterParaResponse(transferenciaVeiculoRepository.save(transferencia));
	}

	@Transactional
	public TransferenciaVeiculoResponse aceitar(Long transferenciaId) {
		TransferenciaVeiculo transferencia = buscarTransferenciaPendente(transferenciaId);
		Usuario usuarioAutenticado = usuarioAutenticadoService.getUsuario();
		validarUsuarioExecutor(
				usuarioAutenticado.getId(),
				transferencia.getDestinatario().getId());

		Usuario destinatario = transferencia.getDestinatario();
		if (!Boolean.TRUE.equals(destinatario.getAtivo())) {
			throw new AcessoNegadoException();
		}
		validarTipoProprietario(destinatario);

		PropriedadeVeiculo propriedadeAtual = autorizacaoVeiculoService.validarProprietarioAtual(
				transferencia.getVeiculo().getId(),
				transferencia.getSolicitante());
		LocalDateTime momentoTransferencia = LocalDateTime.now();

		propriedadeAtual.setDataFim(momentoTransferencia);
		propriedadeVeiculoRepository.save(propriedadeAtual);

		PropriedadeVeiculo novaPropriedade = new PropriedadeVeiculo();
		novaPropriedade.setUsuario(destinatario);
		novaPropriedade.setVeiculo(transferencia.getVeiculo());
		novaPropriedade.setDataInicio(momentoTransferencia);
		novaPropriedade.setDataFim(null);
		propriedadeVeiculoRepository.save(novaPropriedade);

		transferencia.setStatus(StatusTransferencia.ACEITA);
		transferencia.setDataResposta(momentoTransferencia);
		return converterParaResponse(transferenciaVeiculoRepository.save(transferencia));
	}

	@Transactional
	public TransferenciaVeiculoResponse recusar(Long transferenciaId) {
		TransferenciaVeiculo transferencia = buscarTransferenciaPendente(transferenciaId);
		Usuario usuarioAutenticado = usuarioAutenticadoService.getUsuario();
		validarUsuarioExecutor(
				usuarioAutenticado.getId(),
				transferencia.getDestinatario().getId());

		return finalizarTransferencia(transferencia, StatusTransferencia.RECUSADA);
	}

	@Transactional
	public TransferenciaVeiculoResponse cancelar(Long transferenciaId) {
		TransferenciaVeiculo transferencia = buscarTransferenciaPendente(transferenciaId);
		Usuario usuarioAutenticado = usuarioAutenticadoService.getUsuario();
		validarUsuarioExecutor(
				usuarioAutenticado.getId(),
				transferencia.getSolicitante().getId());

		return finalizarTransferencia(transferencia, StatusTransferencia.CANCELADA);
	}

	@Transactional(readOnly = true)
	public List<TransferenciaVeiculoResponse> listarPendentesRecebidas() {
		Usuario destinatario = usuarioAutenticadoService.getUsuario();

		return transferenciaVeiculoRepository
				.findByDestinatarioIdAndStatusOrderByDataSolicitacaoDesc(
						destinatario.getId(),
						StatusTransferencia.PENDENTE).stream()
				.map(this::converterParaResponse)
				.toList();
	}

	private TransferenciaVeiculo buscarTransferenciaPendente(Long transferenciaId) {
		TransferenciaVeiculo transferencia = transferenciaVeiculoRepository.findById(transferenciaId)
				.orElseThrow(() -> new TransferenciaNaoEncontradaException(transferenciaId));

		if (transferencia.getStatus() != StatusTransferencia.PENDENTE) {
			throw new TransferenciaNaoEstaPendenteException(transferenciaId);
		}

		return transferencia;
	}

	private void validarTipoProprietario(Usuario usuario) {
		if (usuario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new UsuarioNaoEhProprietarioException(usuario.getId());
		}
	}

	private void validarUsuarioExecutor(Long usuarioId, Long usuarioEsperadoId) {
		if (!usuarioEsperadoId.equals(usuarioId)) {
			throw new AcessoNegadoException();
		}
	}

	private TransferenciaVeiculoResponse finalizarTransferencia(
			TransferenciaVeiculo transferencia,
			StatusTransferencia status) {
		transferencia.setStatus(status);
		transferencia.setDataResposta(LocalDateTime.now());
		return converterParaResponse(transferenciaVeiculoRepository.save(transferencia));
	}

	private TransferenciaVeiculoResponse converterParaResponse(TransferenciaVeiculo transferencia) {
		return new TransferenciaVeiculoResponse(
				transferencia.getId(),
				transferencia.getVeiculo().getId(),
				transferencia.getVeiculo().getPlaca(),
				transferencia.getSolicitante().getId(),
				transferencia.getSolicitante().getNome(),
				transferencia.getDestinatario().getId(),
				transferencia.getDestinatario().getNome(),
				transferencia.getDataSolicitacao(),
				transferencia.getDataResposta(),
				transferencia.getStatus());
	}
}
