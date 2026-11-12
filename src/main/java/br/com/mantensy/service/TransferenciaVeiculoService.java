package br.com.mantensy.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.TransferenciaVeiculoRequest;
import br.com.mantensy.dto.TransferenciaVeiculoResponse;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.TransferenciaVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusTransferencia;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.DestinatarioTransferenciaInativoException;
import br.com.mantensy.exception.SenhaInvalidaException;
import br.com.mantensy.exception.TransferenciaNaoEncontradaException;
import br.com.mantensy.exception.TransferenciaNaoEstaPendenteException;
import br.com.mantensy.exception.TransferenciaParaMesmoUsuarioException;
import br.com.mantensy.exception.TransferenciaPendenteJaExisteException;
import br.com.mantensy.exception.UsuarioNaoEhProprietarioException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.TransferenciaVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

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
		Veiculo veiculo = buscarVeiculoParaAtualizacao(request.getVeiculoId());
		Usuario solicitante = usuarioAutenticadoService.getUsuario();

		if (!passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash())) {
			throw new SenhaInvalidaException();
		}

		validarTipoProprietario(solicitante);
		autorizacaoVeiculoService.validarProprietarioAtual(veiculo.getId(), solicitante);

		String emailDestinatario = NormalizadorEmail.normalizar(request.getEmailDestinatario());
		Usuario destinatario = usuarioRepository.findByEmail(emailDestinatario)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(emailDestinatario));
		validarTipoProprietario(destinatario);
		if (!Boolean.TRUE.equals(destinatario.getAtivo())) {
			throw new DestinatarioTransferenciaInativoException();
		}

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
		TransferenciaVeiculo transferencia = buscarTransferenciaPendenteAposBloquearVeiculo(transferenciaId);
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
		TransferenciaVeiculo transferencia = buscarTransferenciaPendenteAposBloquearVeiculo(transferenciaId);
		Usuario usuarioAutenticado = usuarioAutenticadoService.getUsuario();
		validarUsuarioExecutor(
				usuarioAutenticado.getId(),
				transferencia.getDestinatario().getId());

		return finalizarTransferencia(transferencia, StatusTransferencia.RECUSADA);
	}

	@Transactional
	public TransferenciaVeiculoResponse cancelar(Long transferenciaId) {
		TransferenciaVeiculo transferencia = buscarTransferenciaPendenteAposBloquearVeiculo(transferenciaId);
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

	@Transactional(readOnly = true)
	public List<TransferenciaVeiculoResponse> listarPendentesEnviadas() {
		Usuario solicitante = usuarioAutenticadoService.getUsuario();

		return transferenciaVeiculoRepository
				.findBySolicitanteIdAndStatusOrderByDataSolicitacaoDesc(
						solicitante.getId(),
						StatusTransferencia.PENDENTE).stream()
				.map(this::converterParaResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<TransferenciaVeiculoResponse> listarEnviadas() {
		Usuario solicitante = usuarioAutenticadoService.getUsuario();

		return transferenciaVeiculoRepository
				.findBySolicitanteIdOrderByDataSolicitacaoDesc(solicitante.getId()).stream()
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

	private TransferenciaVeiculo buscarTransferenciaPendenteAposBloquearVeiculo(Long transferenciaId) {
		Long veiculoId = transferenciaVeiculoRepository.findVeiculoIdById(transferenciaId)
				.orElseThrow(() -> new TransferenciaNaoEncontradaException(transferenciaId));
		buscarVeiculoParaAtualizacao(veiculoId);
		return buscarTransferenciaPendente(transferenciaId);
	}

	private Veiculo buscarVeiculoParaAtualizacao(Long veiculoId) {
		return veiculoRepository.findByIdParaAtualizacao(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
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
				transferencia.getVeiculo().getMarca(),
				transferencia.getVeiculo().getModelo(),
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
