package br.com.autocare.autocare.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.autocare.autocare.dto.ItemRegistroRequest;
import br.com.autocare.autocare.dto.ItemRegistroResponse;
import br.com.autocare.autocare.dto.RegistroVeiculoCadastroRequest;
import br.com.autocare.autocare.dto.RegistroVeiculoResponse;
import br.com.autocare.autocare.entity.Alerta;
import br.com.autocare.autocare.entity.Empresa;
import br.com.autocare.autocare.entity.IntencaoResolucaoAlerta;
import br.com.autocare.autocare.entity.ItemRegistro;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.RegistroVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.OrigemRegistro;
import br.com.autocare.autocare.enums.StatusRegistroVeiculo;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AcessoNegadoException;
import br.com.autocare.autocare.exception.AlertaDuplicadoNoRegistroException;
import br.com.autocare.autocare.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.autocare.autocare.exception.OrigemRegistroInvalidaException;
import br.com.autocare.autocare.exception.RegistroDesatualizadoException;
import br.com.autocare.autocare.exception.RegistroEmpresaProprietarioAlteradoException;
import br.com.autocare.autocare.exception.RegistroJaProcessadoException;
import br.com.autocare.autocare.exception.RegistroVeiculoNaoEncontradoException;
import br.com.autocare.autocare.exception.UsuarioNaoEhEmpresaException;
import br.com.autocare.autocare.exception.VeiculoNaoEncontradoException;
import br.com.autocare.autocare.repository.EmpresaRepository;
import br.com.autocare.autocare.repository.IntencaoResolucaoAlertaRepository;
import br.com.autocare.autocare.repository.ItemRegistroRepository;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.RegistroVeiculoRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@Service
public class RegistroVeiculoService {

	private final RegistroVeiculoRepository registroVeiculoRepository;
	private final ItemRegistroRepository itemRegistroRepository;
	private final IntencaoResolucaoAlertaRepository intencaoResolucaoAlertaRepository;
	private final VeiculoRepository veiculoRepository;
	private final EmpresaRepository empresaRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final RegistroQuilometragemService registroQuilometragemService;
	private final AlertaService alertaService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;

	public RegistroVeiculoService(RegistroVeiculoRepository registroVeiculoRepository,
			ItemRegistroRepository itemRegistroRepository,
			IntencaoResolucaoAlertaRepository intencaoResolucaoAlertaRepository,
			VeiculoRepository veiculoRepository,
			EmpresaRepository empresaRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			RegistroQuilometragemService registroQuilometragemService,
			AlertaService alertaService,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService) {
		this.registroVeiculoRepository = registroVeiculoRepository;
		this.itemRegistroRepository = itemRegistroRepository;
		this.intencaoResolucaoAlertaRepository = intencaoResolucaoAlertaRepository;
		this.veiculoRepository = veiculoRepository;
		this.empresaRepository = empresaRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.registroQuilometragemService = registroQuilometragemService;
		this.alertaService = alertaService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
	}

	@Transactional
	public RegistroVeiculoResponse cadastrar(RegistroVeiculoCadastroRequest request) {
		Veiculo veiculo = buscarVeiculo(request.getVeiculoId());
		Usuario usuarioRegistrador = usuarioAutenticadoService.getUsuario();
		IdentificacaoRegistro identificacao = identificarUsuarioRegistrador(usuarioRegistrador, veiculo);

		registroQuilometragemService.validarQuilometragem(veiculo, request.getQuilometragem());
		validarAlertasDuplicados(request.getItens());

		RegistroVeiculo registro = criarRegistro(request, veiculo, usuarioRegistrador, identificacao);
		RegistroVeiculo registroSalvo = registroVeiculoRepository.save(registro);
		List<ItemRegistro> itensSalvos = itemRegistroRepository.saveAll(criarItens(request.getItens(), registroSalvo));
		List<ResolucaoAlerta> resolucoes = prepararResolucoes(request.getItens(), itensSalvos, veiculo);

		if (registroSalvo.getStatus() == StatusRegistroVeiculo.APROVADO) {
			efetivarRegistroAprovado(registroSalvo, resolucoes);
		} else {
			salvarIntencoesResolucao(resolucoes);
		}

		return converterParaResponse(registroSalvo, itensSalvos);
	}

	@Transactional
	public RegistroVeiculoResponse aprovar(Long id) {
		RegistroVeiculo registro = buscarRegistro(id);
		validarRegistroEmpresarialPendente(registro);

		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(registro.getVeiculo().getId(), proprietario);
		if (registro.getProprietarioNoEnvio() == null
				|| !registro.getProprietarioNoEnvio().getId().equals(proprietario.getId())) {
			throw new RegistroEmpresaProprietarioAlteradoException();
		}

		if (registro.getQuilometragem() < registro.getVeiculo().getQuilometragemAtual()) {
			throw new RegistroDesatualizadoException();
		}

		List<ItemRegistro> itens = itemRegistroRepository.findByRegistroId(id);
		List<ResolucaoAlerta> resolucoes = intencaoResolucaoAlertaRepository
				.findByItemRegistroRegistroId(id).stream()
				.map(intencao -> new ResolucaoAlerta(intencao.getAlerta(), intencao.getItemRegistro()))
				.toList();
		validarResolucoes(resolucoes, registro.getVeiculo());

		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		registro.setDataRespostaProprietario(LocalDateTime.now());
		registroVeiculoRepository.save(registro);
		efetivarRegistroAprovado(registro, resolucoes);
		intencaoResolucaoAlertaRepository.deleteByItemRegistroRegistroId(id);

		return converterParaResponse(registro, itens);
	}

	@Transactional
	public RegistroVeiculoResponse recusar(Long id) {
		RegistroVeiculo registro = buscarRegistro(id);
		validarRegistroEmpresarialPendente(registro);

		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(registro.getVeiculo().getId(), proprietario);

		registro.setStatus(StatusRegistroVeiculo.RECUSADO);
		registro.setDataRespostaProprietario(LocalDateTime.now());
		intencaoResolucaoAlertaRepository.deleteByItemRegistroRegistroId(id);
		RegistroVeiculo registroSalvo = registroVeiculoRepository.save(registro);

		return converterParaResponse(registroSalvo, itemRegistroRepository.findByRegistroId(id));
	}

	public RegistroVeiculoResponse buscarPorId(Long id) {
		RegistroVeiculo registro = buscarRegistro(id);
		Usuario usuario = usuarioAutenticadoService.getUsuario();
		validarAcessoAoRegistro(registro, usuario);

		return converterParaResponse(registro, itemRegistroRepository.findByRegistroId(id));
	}

	public List<RegistroVeiculoResponse> listarPorVeiculo(Long veiculoId) {
		buscarVeiculo(veiculoId);
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(veiculoId, proprietario);

		return registroVeiculoRepository
				.findByVeiculoIdAndStatusOrderByDataDesc(veiculoId, StatusRegistroVeiculo.APROVADO).stream()
				.map(registro -> converterParaResponse(
						registro,
						itemRegistroRepository.findByRegistroId(registro.getId())))
				.toList();
	}

	public List<RegistroVeiculoResponse> listarPendentesMeus() {
		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		if (proprietario.getTipoUsuario() != TipoUsuario.PROPRIETARIO) {
			throw new AcessoNegadoException();
		}

		List<Long> veiculoIds = propriedadeVeiculoRepository
				.findByUsuarioIdAndDataFimIsNull(proprietario.getId()).stream()
				.map(propriedade -> propriedade.getVeiculo().getId())
				.distinct()
				.toList();
		if (veiculoIds.isEmpty()) {
			return List.of();
		}

		return registroVeiculoRepository
				.findByVeiculoIdInAndStatusOrderByDataDesc(
						veiculoIds,
						StatusRegistroVeiculo.PENDENTE_APROVACAO).stream()
				.map(registro -> converterParaResponse(
						registro,
						itemRegistroRepository.findByRegistroId(registro.getId())))
				.toList();
	}

	public List<RegistroVeiculoResponse> listarEnviadosPelaMinhaEmpresa(StatusRegistroVeiculo status) {
		Usuario usuarioEmpresa = usuarioAutenticadoService.getUsuario();
		Empresa empresa = validarRegistroDaEmpresa(usuarioEmpresa);

		List<RegistroVeiculo> registros = status == null
				? registroVeiculoRepository.findByEmpresaIdOrderByDataDesc(empresa.getId())
				: registroVeiculoRepository.findByEmpresaIdAndStatusOrderByDataDesc(
						empresa.getId(),
						status);

		return registros.stream()
				.map(registro -> converterParaResponse(
						registro,
						itemRegistroRepository.findByRegistroId(registro.getId())))
				.toList();
	}

	private RegistroVeiculo criarRegistro(
			RegistroVeiculoCadastroRequest request,
			Veiculo veiculo,
			Usuario usuarioRegistrador,
			IdentificacaoRegistro identificacao) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(usuarioRegistrador);
		registro.setEmpresa(identificacao.empresa());
		registro.setProprietarioNoEnvio(identificacao.proprietarioNoEnvio());
		registro.setTipo(request.getTipo());
		registro.setData(request.getData());
		registro.setQuilometragem(request.getQuilometragem());
		registro.setValorTotal(calcularValorTotal(request.getItens()));
		registro.setObservacao(request.getObservacao());
		registro.setOrigem(identificacao.origem());
		registro.setStatus(identificacao.status());
		registro.setDataRespostaProprietario(
				identificacao.status() == StatusRegistroVeiculo.APROVADO ? LocalDateTime.now() : null);
		return registro;
	}

	private List<ItemRegistro> criarItens(List<ItemRegistroRequest> requests, RegistroVeiculo registro) {
		return requests.stream()
				.map(request -> criarItem(request, registro))
				.toList();
	}

	private List<ResolucaoAlerta> prepararResolucoes(
			List<ItemRegistroRequest> itensRequest,
			List<ItemRegistro> itensSalvos,
			Veiculo veiculo) {
		List<ResolucaoAlerta> resolucoes = new ArrayList<>();
		for (int indice = 0; indice < itensRequest.size(); indice++) {
			List<Long> alertasResolvidosIds = itensRequest.get(indice).getAlertasResolvidosIds();
			if (alertasResolvidosIds == null) {
				continue;
			}

			ItemRegistro itemResolucao = itensSalvos.get(indice);
			for (Long alertaId : alertasResolvidosIds) {
				Alerta alerta = alertaService.buscarAlertaAtivoDoVeiculo(alertaId, veiculo);
				resolucoes.add(new ResolucaoAlerta(alerta, itemResolucao));
			}
		}
		return resolucoes;
	}

	private void salvarIntencoesResolucao(List<ResolucaoAlerta> resolucoes) {
		List<IntencaoResolucaoAlerta> intencoes = resolucoes.stream()
				.map(resolucao -> {
					IntencaoResolucaoAlerta intencao = new IntencaoResolucaoAlerta();
					intencao.setItemRegistro(resolucao.itemResolucao());
					intencao.setAlerta(resolucao.alerta());
					return intencao;
				})
				.toList();
		if (!intencoes.isEmpty()) {
			intencaoResolucaoAlertaRepository.saveAll(intencoes);
		}
	}

	private void efetivarRegistroAprovado(
			RegistroVeiculo registro,
			List<ResolucaoAlerta> resolucoes) {
		validarResolucoes(resolucoes, registro.getVeiculo());
		registroQuilometragemService.atualizarPorRegistro(
				registro.getVeiculo(),
				registro.getQuilometragem(),
				registro.getTipo());
		resolucoes.forEach(resolucao -> alertaService.resolverAlerta(
				resolucao.alerta(),
				resolucao.itemResolucao(),
				registro.getVeiculo()));
		alertaService.processarAlertasDoVeiculo(registro.getVeiculo().getId());
	}

	private void validarResolucoes(List<ResolucaoAlerta> resolucoes, Veiculo veiculo) {
		resolucoes.forEach(resolucao -> alertaService.validarAlertaAtivoDoVeiculo(
				resolucao.alerta(),
				veiculo));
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

	private IdentificacaoRegistro identificarUsuarioRegistrador(Usuario usuarioRegistrador, Veiculo veiculo) {
		if (usuarioRegistrador.getTipoUsuario() == TipoUsuario.PROPRIETARIO) {
			autorizacaoVeiculoService.validarProprietarioAtual(veiculo.getId(), usuarioRegistrador);
			return new IdentificacaoRegistro(
					OrigemRegistro.PROPRIETARIO,
					null,
					null,
					StatusRegistroVeiculo.APROVADO);
		}

		if (usuarioRegistrador.getTipoUsuario() == TipoUsuario.EMPRESA) {
			Empresa empresa = validarRegistroDaEmpresa(usuarioRegistrador);
			PropriedadeVeiculo propriedadeAtual = autorizacaoVeiculoService.buscarPropriedadeAtual(veiculo.getId());
			return new IdentificacaoRegistro(
					OrigemRegistro.EMPRESA,
					empresa,
					propriedadeAtual.getUsuario(),
					StatusRegistroVeiculo.PENDENTE_APROVACAO);
		}

		throw new OrigemRegistroInvalidaException();
	}

	private void validarRegistroEmpresarialPendente(RegistroVeiculo registro) {
		if (registro.getStatus() != StatusRegistroVeiculo.PENDENTE_APROVACAO
				|| registro.getOrigem() != OrigemRegistro.EMPRESA) {
			throw new RegistroJaProcessadoException();
		}
	}

	private void validarAcessoAoRegistro(RegistroVeiculo registro, Usuario usuario) {
		if (usuario.getTipoUsuario() == TipoUsuario.PROPRIETARIO) {
			autorizacaoVeiculoService.validarProprietarioAtual(registro.getVeiculo().getId(), usuario);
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

	private Veiculo buscarVeiculo(Long veiculoId) {
		return veiculoRepository.findById(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
	}

	private RegistroVeiculo buscarRegistro(Long id) {
		return registroVeiculoRepository.findById(id)
				.orElseThrow(() -> new RegistroVeiculoNaoEncontradoException(id));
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
		String nomeFantasiaEmpresa = registro.getEmpresa() == null
				? null
				: registro.getEmpresa().getNomeFantasia();

		return new RegistroVeiculoResponse(
				registro.getId(),
				registro.getVeiculo().getId(),
				registro.getVeiculo().getPlaca(),
				registro.getUsuarioRegistrador().getId(),
				empresaId,
				nomeFantasiaEmpresa,
				registro.getTipo(),
				registro.getData(),
				registro.getQuilometragem(),
				registro.getValorTotal(),
				registro.getObservacao(),
				registro.getOrigem(),
				registro.getStatus(),
				registro.getDataRespostaProprietario(),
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

	private record IdentificacaoRegistro(
			OrigemRegistro origem,
			Empresa empresa,
			Usuario proprietarioNoEnvio,
			StatusRegistroVeiculo status) {
	}

	private record ResolucaoAlerta(Alerta alerta, ItemRegistro itemResolucao) {
	}
}
