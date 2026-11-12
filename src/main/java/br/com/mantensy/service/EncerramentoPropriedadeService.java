package br.com.mantensy.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.EncerramentoPropriedadeRequest;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.StatusTransferencia;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.PropriedadeAtualNaoEncontradaException;
import br.com.mantensy.exception.RegistroPendenteImpedeEncerramentoException;
import br.com.mantensy.exception.SenhaEncerramentoPropriedadeInvalidaException;
import br.com.mantensy.exception.TransferenciaPendenteImpedeEncerramentoException;
import br.com.mantensy.exception.UsuarioNaoAutenticadoException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.TransferenciaVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@Service
public class EncerramentoPropriedadeService {

	private final VeiculoRepository veiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final TransferenciaVeiculoRepository transferenciaVeiculoRepository;
	private final RegistroVeiculoRepository registroVeiculoRepository;
	private final AutorizacaoOficinaRepository autorizacaoOficinaRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final PasswordEncoder passwordEncoder;

	public EncerramentoPropriedadeService(
			VeiculoRepository veiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			TransferenciaVeiculoRepository transferenciaVeiculoRepository,
			RegistroVeiculoRepository registroVeiculoRepository,
			AutorizacaoOficinaRepository autorizacaoOficinaRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			PasswordEncoder passwordEncoder) {
		this.veiculoRepository = veiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.transferenciaVeiculoRepository = transferenciaVeiculoRepository;
		this.registroVeiculoRepository = registroVeiculoRepository;
		this.autorizacaoOficinaRepository = autorizacaoOficinaRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public void encerrar(Long veiculoId, EncerramentoPropriedadeRequest request) {
		Veiculo veiculo = veiculoRepository.findByIdParaAtualizacao(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
		Usuario proprietario = usuarioAutenticadoService.getUsuario();

		if (!Boolean.TRUE.equals(proprietario.getAtivo())) {
			throw new UsuarioNaoAutenticadoException();
		}
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}

		PropriedadeVeiculo propriedadeAtual = propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(veiculo.getId())
				.orElseThrow(() -> new PropriedadeAtualNaoEncontradaException(veiculo.getId()));
		if (!propriedadeAtual.getUsuario().getId().equals(proprietario.getId())) {
			throw new AcessoNegadoException();
		}
		if (!passwordEncoder.matches(request.getSenhaAtual(), proprietario.getSenhaHash())) {
			throw new SenhaEncerramentoPropriedadeInvalidaException();
		}

		if (transferenciaVeiculoRepository.existsByVeiculoIdAndStatus(
				veiculo.getId(), StatusTransferencia.PENDENTE)) {
			throw new TransferenciaPendenteImpedeEncerramentoException();
		}
		if (registroVeiculoRepository.existsByVeiculoIdAndStatusAndProprietarioNoEnvioId(
				veiculo.getId(),
				StatusRegistroVeiculo.PENDENTE_APROVACAO,
				proprietario.getId())) {
			throw new RegistroPendenteImpedeEncerramentoException();
		}

		LocalDateTime agora = LocalDateTime.now();
		List<AutorizacaoOficina> autorizacoesNaoUtilizadas = autorizacaoOficinaRepository
				.findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(veiculo.getId());
		autorizacoesNaoUtilizadas.forEach(autorizacao -> autorizacao.setDataRevogacao(agora));
		autorizacaoOficinaRepository.saveAllAndFlush(autorizacoesNaoUtilizadas);

		propriedadeAtual.setDataFim(agora);
		propriedadeVeiculoRepository.save(propriedadeAtual);
	}
}
