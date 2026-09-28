package br.com.autocare.autocare.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.VeiculoCadastroRequest;
import br.com.autocare.autocare.dto.VeiculoResponse;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.PlacaJaCadastradaException;
import br.com.autocare.autocare.exception.UsuarioNaoEhProprietarioException;
import br.com.autocare.autocare.exception.UsuarioNaoEncontradoException;
import br.com.autocare.autocare.exception.VeiculoNaoEncontradoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.UsuarioRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@Service
public class VeiculoService {

	private final VeiculoRepository veiculoRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final UsuarioRepository usuarioRepository;
	private final RegistroQuilometragemService registroQuilometragemService;

	public VeiculoService(VeiculoRepository veiculoRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			UsuarioRepository usuarioRepository,
			RegistroQuilometragemService registroQuilometragemService) {
		this.veiculoRepository = veiculoRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.usuarioRepository = usuarioRepository;
		this.registroQuilometragemService = registroQuilometragemService;
	}

	@Transactional
	public VeiculoResponse cadastrar(VeiculoCadastroRequest request) {
		Usuario proprietario = usuarioRepository.findById(request.getProprietarioId())
				.orElseThrow(() -> new UsuarioNaoEncontradoException(request.getProprietarioId()));

		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new UsuarioNaoEhProprietarioException(proprietario.getId());
		}

		String placaNormalizada = normalizarPlaca(request.getPlaca());

		if (veiculoRepository.existsByPlaca(placaNormalizada)) {
			throw new PlacaJaCadastradaException();
		}

		Veiculo veiculo = new Veiculo();
		veiculo.setPlaca(placaNormalizada);
		veiculo.setMarca(request.getMarca());
		veiculo.setModelo(request.getModelo());
		veiculo.setAno(request.getAno());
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

		PropriedadeVeiculo propriedadeAtual = propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(id)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(id));

		return converterParaResponse(veiculo, propriedadeAtual.getUsuario().getId());
	}

	public List<VeiculoResponse> listarPorProprietario(Long usuarioId) {
		usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new UsuarioNaoEncontradoException(usuarioId));

		return propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(usuarioId).stream()
				.map(propriedade -> converterParaResponse(
						propriedade.getVeiculo(),
						propriedade.getUsuario().getId()))
				.toList();
	}

	private String normalizarPlaca(String placa) {
		return placa.replace("-", "")
				.replace(" ", "")
				.toUpperCase(Locale.ROOT);
	}

	private VeiculoResponse converterParaResponse(Veiculo veiculo, Long proprietarioId) {
		return new VeiculoResponse(
				veiculo.getId(),
				veiculo.getPlaca(),
				veiculo.getMarca(),
				veiculo.getModelo(),
				veiculo.getAno(),
				veiculo.getQuilometragemAtual(),
				proprietarioId);
	}
}
