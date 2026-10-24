package br.com.autocare.autocare.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.ItemRegistroRequest;
import br.com.autocare.autocare.dto.ItemRegistroResponse;
import br.com.autocare.autocare.dto.RegistroVeiculoCadastroRequest;
import br.com.autocare.autocare.dto.RegistroVeiculoResponse;
import br.com.autocare.autocare.entity.Empresa;
import br.com.autocare.autocare.entity.ItemRegistro;
import br.com.autocare.autocare.entity.RegistroVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.OrigemRegistro;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AlertaDuplicadoNoRegistroException;
import br.com.autocare.autocare.exception.AcessoNegadoException;
import br.com.autocare.autocare.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.autocare.autocare.exception.OrigemRegistroInvalidaException;
import br.com.autocare.autocare.exception.RegistroVeiculoNaoEncontradoException;
import br.com.autocare.autocare.exception.UsuarioNaoEhEmpresaException;
import br.com.autocare.autocare.exception.VeiculoNaoEncontradoException;
import br.com.autocare.autocare.repository.EmpresaRepository;
import br.com.autocare.autocare.repository.ItemRegistroRepository;
import br.com.autocare.autocare.repository.RegistroVeiculoRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@Service
public class RegistroVeiculoService {

	private final RegistroVeiculoRepository registroVeiculoRepository;
	private final ItemRegistroRepository itemRegistroRepository;
	private final VeiculoRepository veiculoRepository;
	private final EmpresaRepository empresaRepository;
	private final RegistroQuilometragemService registroQuilometragemService;
	private final AlertaService alertaService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;

	public RegistroVeiculoService(RegistroVeiculoRepository registroVeiculoRepository,
			ItemRegistroRepository itemRegistroRepository,
			VeiculoRepository veiculoRepository,
			EmpresaRepository empresaRepository,
			RegistroQuilometragemService registroQuilometragemService,
			AlertaService alertaService,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService) {
		this.registroVeiculoRepository = registroVeiculoRepository;
		this.itemRegistroRepository = itemRegistroRepository;
		this.veiculoRepository = veiculoRepository;
		this.empresaRepository = empresaRepository;
		this.registroQuilometragemService = registroQuilometragemService;
		this.alertaService = alertaService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
	}

	@Transactional
	public RegistroVeiculoResponse cadastrar(RegistroVeiculoCadastroRequest request) {
		Veiculo veiculo = veiculoRepository.findById(request.getVeiculoId())
				.orElseThrow(() -> new VeiculoNaoEncontradoException(request.getVeiculoId()));

		Usuario usuarioRegistrador = usuarioAutenticadoService.getUsuario();

		IdentificacaoRegistro identificacao = identificarUsuarioRegistrador(usuarioRegistrador, veiculo);
		validarAlertasDuplicados(request.getItens());
		Double valorTotal = calcularValorTotal(request.getItens());

		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(usuarioRegistrador);
		registro.setEmpresa(identificacao.empresa());
		registro.setTipo(request.getTipo());
		registro.setData(request.getData());
		registro.setQuilometragem(request.getQuilometragem());
		registro.setValorTotal(valorTotal);
		registro.setObservacao(request.getObservacao());
		registro.setOrigem(identificacao.origem());

		RegistroVeiculo registroSalvo = registroVeiculoRepository.save(registro);

		List<ItemRegistro> itens = request.getItens().stream()
				.map(itemRequest -> criarItem(itemRequest, registroSalvo))
				.toList();
		List<ItemRegistro> itensSalvos = itemRegistroRepository.saveAll(itens);
		resolverAlertasInformados(request.getItens(), itensSalvos, veiculo);
		registroQuilometragemService.atualizarPorRegistro(
				veiculo,
				registroSalvo.getQuilometragem(),
				registroSalvo.getTipo());
		alertaService.processarAlertasDoVeiculo(veiculo.getId());

		return converterParaResponse(registroSalvo, itensSalvos);
	}

	private void validarAlertasDuplicados(List<ItemRegistroRequest> itens) {
		Set<Long> alertasInformados = new HashSet<>();

		for (ItemRegistroRequest item : itens) {
			if (item.getAlertasResolvidosIds() == null) {
				continue;
			}

			for (Long alertaId : item.getAlertasResolvidosIds()) {
				if (!alertasInformados.add(alertaId)) {
					throw new AlertaDuplicadoNoRegistroException(alertaId);
				}
			}
		}
	}

	private void resolverAlertasInformados(
			List<ItemRegistroRequest> itensRequest,
			List<ItemRegistro> itensSalvos,
			Veiculo veiculo) {
		for (int indice = 0; indice < itensRequest.size(); indice++) {
			List<Long> alertasResolvidosIds = itensRequest.get(indice).getAlertasResolvidosIds();
			if (alertasResolvidosIds == null) {
				continue;
			}

			ItemRegistro itemResolucao = itensSalvos.get(indice);
			alertasResolvidosIds.forEach(alertaId ->
					alertaService.resolverAlerta(alertaId, itemResolucao, veiculo));
		}
	}

	public RegistroVeiculoResponse buscarPorId(Long id) {
		RegistroVeiculo registro = registroVeiculoRepository.findById(id)
				.orElseThrow(() -> new RegistroVeiculoNaoEncontradoException(id));
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		validarAcessoAoRegistro(registro, usuario);
		List<ItemRegistro> itens = itemRegistroRepository.findByRegistroId(id);

		return converterParaResponse(registro, itens);
	}

	public List<RegistroVeiculoResponse> listarPorVeiculo(Long veiculoId) {
		veiculoRepository.findById(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, proprietario);

		return registroVeiculoRepository.findByVeiculoIdOrderByDataDesc(veiculoId).stream()
				.map(registro -> converterParaResponse(
						registro,
						itemRegistroRepository.findByRegistroId(registro.getId())))
				.toList();
	}

	private IdentificacaoRegistro identificarUsuarioRegistrador(
			Usuario usuarioRegistrador,
			Veiculo veiculo) {
		if (usuarioRegistrador.getTipoUsuario() == TipoUsuario.PROPRIETARIO) {
			validarRegistroDoProprietario(usuarioRegistrador, veiculo);
			return new IdentificacaoRegistro(OrigemRegistro.PROPRIETARIO, null);
		}

		if (usuarioRegistrador.getTipoUsuario() == TipoUsuario.EMPRESA) {
			Empresa empresa = validarRegistroDaEmpresa(usuarioRegistrador);
			return new IdentificacaoRegistro(OrigemRegistro.EMPRESA, empresa);
		}

		throw new OrigemRegistroInvalidaException();
	}

	private void validarRegistroDoProprietario(Usuario usuarioRegistrador, Veiculo veiculo) {
		autorizacaoVeiculoService.validarProprietarioAtual(veiculo.getId(), usuarioRegistrador);
	}

	private void validarAcessoAoRegistro(RegistroVeiculo registro, Usuario usuario) {
		if (usuario.getTipoUsuario() == TipoUsuario.PROPRIETARIO) {
			autorizacaoVeiculoService.validarProprietarioAtual(
					registro.getVeiculo().getId(),
					usuario);
			return;
		}

		if (usuario.getTipoUsuario() == TipoUsuario.EMPRESA) {
			Empresa empresa = empresaRepository.findByUsuarioId(usuario.getId())
					.orElseThrow(() -> new EmpresaNaoEncontradaParaUsuarioException(usuario.getId()));
			if (registro.getEmpresa() == null || !registro.getEmpresa().getId().equals(empresa.getId())) {
				throw new AcessoNegadoException();
			}
			return;
		}

		throw new AcessoNegadoException();
	}

	private Empresa validarRegistroDaEmpresa(Usuario usuarioRegistrador) {
		if (usuarioRegistrador.getTipoUsuario() != TipoUsuario.EMPRESA) {
			throw new UsuarioNaoEhEmpresaException(usuarioRegistrador.getId());
		}

		return empresaRepository.findByUsuarioId(usuarioRegistrador.getId())
				.orElseThrow(() -> new EmpresaNaoEncontradaParaUsuarioException(usuarioRegistrador.getId()));
	}

	private Double calcularValorTotal(List<ItemRegistroRequest> itens) {
		double valorTotal = itens.stream()
				.mapToDouble(item -> item.getQuantidade() * item.getValorUnitario())
				.sum();

		return Math.round(valorTotal * 100.0) / 100.0;
	}

	private ItemRegistro criarItem(ItemRegistroRequest request, RegistroVeiculo registro) {
		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem(request.getNomeItem());
		item.setQuantidade(request.getQuantidade());
		item.setValorUnitario(request.getValorUnitario());
		item.setIntervaloKm(request.getIntervaloKm());
		item.setIntervaloMeses(request.getIntervaloMeses());

		if (request.getIntervaloKm() != null) {
			item.setQuilometragemLimite(registro.getQuilometragem() + request.getIntervaloKm());
		}

		if (request.getIntervaloMeses() != null) {
			item.setDataLimite(registro.getData().toLocalDate().plusMonths(request.getIntervaloMeses()));
		}

		return item;
	}

	private RegistroVeiculoResponse converterParaResponse(RegistroVeiculo registro, List<ItemRegistro> itens) {
		List<ItemRegistroResponse> itensResponse = itens.stream()
				.map(this::converterItemParaResponse)
				.toList();

		Long empresaId = registro.getEmpresa() == null ? null : registro.getEmpresa().getId();

		return new RegistroVeiculoResponse(
				registro.getId(),
				registro.getVeiculo().getId(),
				registro.getUsuarioRegistrador().getId(),
				empresaId,
				registro.getTipo(),
				registro.getData(),
				registro.getQuilometragem(),
				registro.getValorTotal(),
				registro.getObservacao(),
				registro.getOrigem(),
				itensResponse);
	}

	private ItemRegistroResponse converterItemParaResponse(ItemRegistro item) {
		return new ItemRegistroResponse(
				item.getId(),
				item.getNomeItem(),
				item.getQuantidade(),
				item.getValorUnitario(),
				item.getIntervaloKm(),
				item.getIntervaloMeses(),
				item.getQuilometragemLimite(),
				item.getDataLimite());
	}

	private record IdentificacaoRegistro(OrigemRegistro origem, Empresa empresa) {
	}
}
