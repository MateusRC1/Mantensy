package br.com.mantensy.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.AutorizacaoOficinaGeradaResponse;
import br.com.mantensy.dto.VeiculoAutorizadoResponse;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.CodigoAutorizacaoInvalidoException;
import br.com.mantensy.exception.GeracaoCodigoAutorizacaoException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.AutorizacaoOficinaCandidata;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@Service
public class AutorizacaoOficinaService {

	private static final int VALIDADE_MINUTOS = 30;
	private static final int MAXIMO_TENTATIVAS_GERACAO = 10;

	private final AutorizacaoOficinaRepository autorizacaoOficinaRepository;
	private final VeiculoRepository veiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final PasswordEncoder passwordEncoder;
	private final GeradorCodigoAutorizacao geradorCodigoAutorizacao;
	private final IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao;

	public AutorizacaoOficinaService(
			AutorizacaoOficinaRepository autorizacaoOficinaRepository,
			VeiculoRepository veiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			UsuarioAutenticadoService usuarioAutenticadoService,
			PasswordEncoder passwordEncoder,
			GeradorCodigoAutorizacao geradorCodigoAutorizacao,
			IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao) {
		this.autorizacaoOficinaRepository = autorizacaoOficinaRepository;
		this.veiculoRepository = veiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.passwordEncoder = passwordEncoder;
		this.geradorCodigoAutorizacao = geradorCodigoAutorizacao;
		this.identificadorCodigoAutorizacao = identificadorCodigoAutorizacao;
	}

	@Transactional
	public AutorizacaoOficinaGeradaResponse gerar(Long veiculoId) {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}

		Veiculo veiculo = veiculoRepository.findByIdParaAtualizacao(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
		validarProprietarioAtual(veiculo, proprietario);

		LocalDateTime agora = LocalDateTime.now();
		List<AutorizacaoOficina> autorizacoesAnteriores = autorizacaoOficinaRepository
				.findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNullAndDataExpiracaoAfter(
						veiculo.getId(),
						agora);
		autorizacoesAnteriores.forEach(autorizacao -> autorizacao.setDataRevogacao(agora));
		autorizacaoOficinaRepository.saveAll(autorizacoesAnteriores);

		LocalDateTime dataExpiracao = agora.plusMinutes(VALIDADE_MINUTOS);
		List<AutorizacaoOficinaCandidata> codigosLegados = autorizacaoOficinaRepository.findCandidatasLegadas();
		for (int tentativa = 0; tentativa < MAXIMO_TENTATIVAS_GERACAO; tentativa++) {
			String codigo = normalizarCodigo(geradorCodigoAutorizacao.gerar());
			String codigoIdentificador = identificadorCodigoAutorizacao.gerar(codigo);
			if (autorizacaoOficinaRepository.existsByCodigoIdentificador(codigoIdentificador)
					|| correspondeAAlgumHash(codigo, codigosLegados)) {
				continue;
			}

			boolean inserida = autorizacaoOficinaRepository.inserirSeIdentificadorDisponivel(
					veiculo.getId(),
					proprietario.getId(),
					passwordEncoder.encode(codigo),
					codigoIdentificador,
					agora,
					dataExpiracao);
			if (inserida) {
				return new AutorizacaoOficinaGeradaResponse(codigo, dataExpiracao);
			}
		}

		throw new GeracaoCodigoAutorizacaoException();
	}

	@Transactional(readOnly = true)
	public VeiculoAutorizadoResponse validar(String codigoInformado) {
		Veiculo veiculo = validarEObterVeiculo(codigoInformado);
		return new VeiculoAutorizadoResponse(
				veiculo.getMarca(),
				veiculo.getModelo(),
				veiculo.getPlaca(),
				veiculo.getAno(),
				veiculo.getTipoCombustivel());
	}

	Veiculo validarEObterVeiculo(String codigoInformado) {
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		if (usuario.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new AcessoNegadoException();
		}

		String codigo = normalizarCodigo(codigoInformado);
		String codigoIdentificador = identificadorCodigoAutorizacao.gerar(codigo);
		AutorizacaoOficina autorizacao = localizarAutorizacao(codigo, codigoIdentificador);
		validarAutorizacao(autorizacao, codigo, LocalDateTime.now());

		return autorizacao.getVeiculo();
	}

	@Transactional
	public PreparacaoConsumo prepararConsumo(String codigoInformado, Usuario usuarioEmpresa) {
		if (usuarioEmpresa.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new AcessoNegadoException();
		}

		String codigo = normalizarCodigo(codigoInformado);
		String codigoIdentificador = identificadorCodigoAutorizacao.gerar(codigo);
		AutorizacaoOficinaCandidata candidata = localizarCandidata(codigo, codigoIdentificador);
		Veiculo veiculo = veiculoRepository.findByIdParaAtualizacao(candidata.getVeiculoId())
				.orElseThrow(CodigoAutorizacaoInvalidoException::new);
		AutorizacaoOficina autorizacao = autorizacaoOficinaRepository.findByIdParaAtualizacao(candidata.getId())
				.orElseThrow(CodigoAutorizacaoInvalidoException::new);

		validarAutorizacao(autorizacao, codigo, LocalDateTime.now());
		if (!autorizacao.getVeiculo().getId().equals(veiculo.getId())) {
			throw new CodigoAutorizacaoInvalidoException();
		}

		return new PreparacaoConsumo(autorizacao, veiculo);
	}

	public void marcarUtilizada(AutorizacaoOficina autorizacao, Empresa empresa) {
		autorizacao.setDataUtilizacao(LocalDateTime.now());
		autorizacao.setEmpresaUtilizadora(empresa);
		autorizacaoOficinaRepository.save(autorizacao);
	}

	private AutorizacaoOficina localizarAutorizacao(String codigo, String codigoIdentificador) {
		return autorizacaoOficinaRepository.findByCodigoIdentificador(codigoIdentificador)
				.orElseGet(() -> localizarCandidataPorHash(codigo).map(candidata ->
						autorizacaoOficinaRepository.findById(candidata.getId())
								.orElseThrow(CodigoAutorizacaoInvalidoException::new))
						.orElseThrow(CodigoAutorizacaoInvalidoException::new));
	}

	private AutorizacaoOficinaCandidata localizarCandidata(String codigo, String codigoIdentificador) {
		return autorizacaoOficinaRepository.findCandidataByCodigoIdentificador(codigoIdentificador)
				.or(() -> localizarCandidataPorHash(codigo))
				.orElseThrow(CodigoAutorizacaoInvalidoException::new);
	}

	private Optional<AutorizacaoOficinaCandidata> localizarCandidataPorHash(String codigo) {
		return autorizacaoOficinaRepository.findCandidatasLegadas().stream()
				.filter(candidata -> passwordEncoder.matches(codigo, candidata.getCodigoHash()))
				.findFirst();
	}

	private boolean correspondeAAlgumHash(String codigo, List<AutorizacaoOficinaCandidata> candidatas) {
		return candidatas.stream()
				.anyMatch(candidata -> passwordEncoder.matches(codigo, candidata.getCodigoHash()));
	}

	private void validarAutorizacao(
			AutorizacaoOficina autorizacao,
			String codigo,
			LocalDateTime agora) {
		if (autorizacao.getDataUtilizacao() != null
				|| autorizacao.getDataRevogacao() != null
				|| autorizacao.getDataExpiracao() == null
				|| !autorizacao.getDataExpiracao().isAfter(agora)
				|| !passwordEncoder.matches(codigo, autorizacao.getCodigoHash())) {
			throw new CodigoAutorizacaoInvalidoException();
		}

		PropriedadeVeiculo propriedadeAtual = propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(autorizacao.getVeiculo().getId())
				.orElseThrow(CodigoAutorizacaoInvalidoException::new);
		if (!propriedadeAtual.getUsuario().getId().equals(autorizacao.getProprietarioGerador().getId())) {
			throw new CodigoAutorizacaoInvalidoException();
		}
	}

	private void validarProprietarioAtual(Veiculo veiculo, Usuario proprietario) {
		PropriedadeVeiculo propriedadeAtual = propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(veiculo.getId())
				.orElseThrow(AcessoNegadoException::new);
		if (!propriedadeAtual.getUsuario().getId().equals(proprietario.getId())) {
			throw new AcessoNegadoException();
		}
	}

	private String normalizarCodigo(String codigo) {
		if (codigo == null || codigo.isBlank()) {
			throw new CodigoAutorizacaoInvalidoException();
		}
		return codigo.trim().toUpperCase(Locale.ROOT);
	}

	public record PreparacaoConsumo(AutorizacaoOficina autorizacao, Veiculo veiculo) {
	}
}
