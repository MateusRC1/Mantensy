package br.com.mantensy.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.VeiculoAtualizacaoRequest;
import br.com.mantensy.dto.VeiculoCadastroRequest;
import br.com.mantensy.dto.VeiculoResponse;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.PlacaJaCadastradaException;
import br.com.mantensy.exception.UsuarioNaoEhProprietarioException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@Service
public class VeiculoService {

	private final VeiculoRepository veiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final RegistroQuilometragemService registroQuilometragemService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;

	public VeiculoService(VeiculoRepository veiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			RegistroQuilometragemService registroQuilometragemService,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService) {
		this.veiculoRepository = veiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.registroQuilometragemService = registroQuilometragemService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
	}

	@Transactional
	public VeiculoResponse cadastrar(VeiculoCadastroRequest request) {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();

		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new UsuarioNaoEhProprietarioException(proprietario.getId());
		}

		String placaNormalizada = NormalizadorPlaca.normalizar(request.getPlaca());
		ValidadorAnoVeiculo.validar(request.getAno());

		if (veiculoRepository.existsByPlaca(placaNormalizada)) {
			throw new PlacaJaCadastradaException();
		}

		Veiculo veiculo = new Veiculo();
		veiculo.setPlaca(placaNormalizada);
		veiculo.setMarca(request.getMarca().trim());
		veiculo.setModelo(request.getModelo().trim());
		veiculo.setAno(request.getAno());
		veiculo.setTipoCombustivel(request.getTipoCombustivel());
		veiculo.setQuilometragemAtual(request.getQuilometragemAtual());

		Veiculo veiculoSalvo = veiculoRepository.save(veiculo);

		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculoSalvo);
		propriedade.setDataInicio(LocalDateTime.now());
		propriedade.setDataFim(null);
		propriedadeVeiculoRepository.save(propriedade);
		registroQuilometragemService.registrarInicial(veiculoSalvo);

		return converterParaResponse(veiculoSalvo, proprietario.getId());
	}

	public VeiculoResponse buscarPorId(Long id) {
		Veiculo veiculo = veiculoRepository.findById(id)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(id));
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		PropriedadeVeiculo propriedadeAtual = autorizacaoVeiculoService
				.validarProprietarioAtual(id, usuario);

		return converterParaResponse(veiculo, propriedadeAtual.getUsuario().getId());
	}

	public List<VeiculoResponse> listarMeus() {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();

		return propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(proprietario.getId()).stream()
				.map(propriedade -> converterParaResponse(
						propriedade.getVeiculo(),
						propriedade.getUsuario().getId()))
				.toList();
	}

	@Transactional
	public VeiculoResponse atualizar(Long id, VeiculoAtualizacaoRequest request) {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}

		Veiculo veiculo = veiculoRepository.findByIdParaAtualizacao(id)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(id));
		PropriedadeVeiculo propriedadeAtual = autorizacaoVeiculoService
				.validarProprietarioAtual(id, proprietario);

		String placaNormalizada = NormalizadorPlaca.normalizar(request.getPlaca());
		ValidadorAnoVeiculo.validar(request.getAno());
		if (veiculoRepository.existsByPlacaAndIdNot(placaNormalizada, id)) {
			throw new PlacaJaCadastradaException();
		}

		veiculo.setMarca(request.getMarca().trim());
		veiculo.setModelo(request.getModelo().trim());
		veiculo.setPlaca(placaNormalizada);
		veiculo.setAno(request.getAno());
		veiculo.setTipoCombustivel(request.getTipoCombustivel());
		Veiculo veiculoSalvo = veiculoRepository.save(veiculo);

		return converterParaResponse(veiculoSalvo, propriedadeAtual.getUsuario().getId());
	}

	private VeiculoResponse converterParaResponse(Veiculo veiculo, Long proprietarioId) {
		return new VeiculoResponse(
				veiculo.getId(),
				veiculo.getPlaca(),
				veiculo.getMarca(),
				veiculo.getModelo(),
				veiculo.getAno(),
				veiculo.getQuilometragemAtual(),
				veiculo.getTipoCombustivel(),
				proprietarioId,
				veiculo.getFotoArquivo() != null);
	}
}
