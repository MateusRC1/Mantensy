package br.com.mantensy.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.ItemRegistroRequest;
import br.com.mantensy.dto.ItemRegistroResponse;
import br.com.mantensy.dto.RegistroVeiculoAprovacaoRequest;
import br.com.mantensy.dto.RegistroVeiculoCadastroRequest;
import br.com.mantensy.dto.RegistroVeiculoResponse;
import br.com.mantensy.dto.ResolucaoAlertaRequest;
import br.com.mantensy.entity.Alerta;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.ProdutoAbastecimento;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.AlertaDuplicadoNoRegistroException;
import br.com.mantensy.exception.AlertaResolucaoDuplicadoException;
import br.com.mantensy.exception.EmpresaNaoEncontradaParaUsuarioException;
import br.com.mantensy.exception.ItemResolucaoDuplicadoException;
import br.com.mantensy.exception.ItemResolucaoInvalidoException;
import br.com.mantensy.exception.IntervaloAbastecimentoNaoPermitidoException;
import br.com.mantensy.exception.OrigemRegistroInvalidaException;
import br.com.mantensy.exception.ProdutoAbastecimentoInvalidoException;
import br.com.mantensy.exception.RegistroDesatualizadoException;
import br.com.mantensy.exception.RegistroEmpresaProprietarioAlteradoException;
import br.com.mantensy.exception.RegistroJaProcessadoException;
import br.com.mantensy.exception.RegistroVeiculoNaoEncontradoException;
import br.com.mantensy.exception.ResolucaoAlertaEmpresaNaoPermitidaException;
import br.com.mantensy.exception.ResolucaoAlertaNaoPermitidaException;
import br.com.mantensy.exception.TipoCombustivelVeiculoNaoInformadoException;
import br.com.mantensy.exception.UsuarioNaoEhEmpresaException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.exception.VeiculoObrigatorioRegistroException;
import br.com.mantensy.repository.EmpresaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@Service
public class RegistroVeiculoService {

	private final RegistroVeiculoRepository registroVeiculoRepository;
	private final ItemRegistroRepository itemRegistroRepository;
	private final VeiculoRepository veiculoRepository;
	private final EmpresaRepository empresaRepository;
	private final PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	private final RegistroQuilometragemService registroQuilometragemService;
	private final AlertaService alertaService;
	private final UsuarioAutenticadoService usuarioAutenticadoService;
	private final AutorizacaoVeiculoService autorizacaoVeiculoService;
	private final AutorizacaoOficinaService autorizacaoOficinaService;

	public RegistroVeiculoService(RegistroVeiculoRepository registroVeiculoRepository,
			ItemRegistroRepository itemRegistroRepository,
			VeiculoRepository veiculoRepository,
			EmpresaRepository empresaRepository,
			PropriedadeVeiculoRepository propriedadeVeiculoRepository,
			RegistroQuilometragemService registroQuilometragemService,
			AlertaService alertaService,
			UsuarioAutenticadoService usuarioAutenticadoService,
			AutorizacaoVeiculoService autorizacaoVeiculoService,
			AutorizacaoOficinaService autorizacaoOficinaService) {
		this.registroVeiculoRepository = registroVeiculoRepository;
		this.itemRegistroRepository = itemRegistroRepository;
		this.veiculoRepository = veiculoRepository;
		this.empresaRepository = empresaRepository;
		this.propriedadeVeiculoRepository = propriedadeVeiculoRepository;
		this.registroQuilometragemService = registroQuilometragemService;
		this.alertaService = alertaService;
		this.usuarioAutenticadoService = usuarioAutenticadoService;
		this.autorizacaoVeiculoService = autorizacaoVeiculoService;
		this.autorizacaoOficinaService = autorizacaoOficinaService;
	}

	@Transactional
	public RegistroVeiculoResponse cadastrar(RegistroVeiculoCadastroRequest request) {
		Usuario usuarioRegistrador = usuarioAutenticadoService.getUsuario();
		ContextoCadastro contexto = prepararContextoCadastro(request, usuarioRegistrador);
		Veiculo veiculo = contexto.veiculo();
		IdentificacaoRegistro identificacao = contexto.identificacao();

		validarIntervalosPermitidos(request.getTipo(), request.getItens());
		registroQuilometragemService.validarQuilometragem(veiculo, request.getQuilometragem());
		validarResolucaoNoCadastro(identificacao.origem(), request.getTipo(), request.getItens());
		validarAlertasDuplicados(request.getItens());
		validarProdutosAbastecimento(request.getTipo(), veiculo, request.getItens());

		RegistroVeiculo registro = criarRegistro(request, veiculo, usuarioRegistrador, identificacao);
		RegistroVeiculo registroSalvo = registroVeiculoRepository.save(registro);
		List<ItemRegistro> itensSalvos = itemRegistroRepository.saveAll(criarItens(request.getItens(), registroSalvo));
		if (registroSalvo.getStatus() == StatusRegistroVeiculo.APROVADO) {
			List<ResolucaoAlerta> resolucoes = prepararResolucoesCadastro(
					request.getItens(),
					itensSalvos,
					veiculo);
			efetivarRegistroAprovado(registroSalvo, resolucoes);
		}
		if (contexto.autorizacaoOficina() != null) {
			autorizacaoOficinaService.marcarUtilizada(
					contexto.autorizacaoOficina(),
					identificacao.empresa());
		}

		return converterParaResponse(registroSalvo, itensSalvos);
	}

	private ContextoCadastro prepararContextoCadastro(
			RegistroVeiculoCadastroRequest request,
			Usuario usuarioRegistrador) {
		if (usuarioRegistrador.getTipoUsuario() == TipoUsuario.PROPRIETARIO) {
			if (request.getVeiculoId() == null) {
				throw new VeiculoObrigatorioRegistroException();
			}
			Veiculo veiculo = buscarVeiculoParaAtualizacao(request.getVeiculoId());
			return new ContextoCadastro(
					veiculo,
					null,
					identificarUsuarioRegistrador(usuarioRegistrador, veiculo));
		}

		if (usuarioRegistrador.getTipoUsuario() == TipoUsuario.EMPRESA) {
			validarRegistroDaEmpresa(usuarioRegistrador);
			AutorizacaoOficinaService.PreparacaoConsumo preparacao = autorizacaoOficinaService
					.prepararConsumo(request.getCodigoAutorizacao(), usuarioRegistrador);
			return new ContextoCadastro(
					preparacao.veiculo(),
					preparacao.autorizacao(),
					identificarUsuarioRegistrador(usuarioRegistrador, preparacao.veiculo()));
		}

		throw new OrigemRegistroInvalidaException();
	}

	@Transactional
	public RegistroVeiculoResponse aprovar(Long id, RegistroVeiculoAprovacaoRequest request) {
		Veiculo veiculo = bloquearVeiculoDoRegistro(id);
		RegistroVeiculo registro = buscarRegistro(id);
		validarRegistroEmpresarialPendente(registro);
		registro.setVeiculo(veiculo);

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
		List<ResolucaoAlerta> resolucoes = prepararResolucoesAprovacao(request, registro, itens);
		validarResolucoes(resolucoes, registro.getVeiculo());

		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		registro.setDataRespostaProprietario(LocalDateTime.now());
		registroVeiculoRepository.save(registro);
		efetivarRegistroAprovado(registro, resolucoes);

		return converterParaResponse(registro, itens);
	}

	@Transactional
	public RegistroVeiculoResponse recusar(Long id) {
		Veiculo veiculo = bloquearVeiculoDoRegistro(id);
		RegistroVeiculo registro = buscarRegistro(id);
		validarRegistroEmpresarialPendente(registro);
		registro.setVeiculo(veiculo);

		Usuario proprietario = usuarioAutenticadoService.getUsuario();
		autorizacaoVeiculoService.validarProprietarioAtual(registro.getVeiculo().getId(), proprietario);

		registro.setStatus(StatusRegistroVeiculo.RECUSADO);
		registro.setDataRespostaProprietario(LocalDateTime.now());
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

	private List<ResolucaoAlerta> prepararResolucoesCadastro(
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

	private List<ResolucaoAlerta> prepararResolucoesAprovacao(
			RegistroVeiculoAprovacaoRequest request,
			RegistroVeiculo registro,
			List<ItemRegistro> itens) {
		List<ResolucaoAlertaRequest> resolucoesRequest = request.getResolucoesAlertas() == null
				? List.of()
				: request.getResolucoesAlertas();
		if (resolucoesRequest.isEmpty()) {
			return List.of();
		}

		if (registro.getTipo() == TipoRegistro.ABASTECIMENTO) {
			throw new ResolucaoAlertaNaoPermitidaException();
		}

		Map<Long, ItemRegistro> itensPorId = new HashMap<>();
		itens.forEach(item -> itensPorId.put(item.getId(), item));
		validarDuplicidadesAprovacao(resolucoesRequest);
		List<ResolucaoAlerta> resolucoes = new ArrayList<>();

		for (ResolucaoAlertaRequest resolucaoRequest : resolucoesRequest) {
			ItemRegistro itemResolucao = itensPorId.get(resolucaoRequest.getItemRegistroId());
			if (itemResolucao == null) {
				throw new ItemResolucaoInvalidoException(resolucaoRequest.getItemRegistroId());
			}

			Alerta alerta = alertaService.buscarAlertaAtivoDoVeiculo(
					resolucaoRequest.getAlertaId(),
					registro.getVeiculo());
			resolucoes.add(new ResolucaoAlerta(alerta, itemResolucao));
		}

		return resolucoes;
	}

	private void validarDuplicidadesAprovacao(List<ResolucaoAlertaRequest> resolucoes) {
		Set<Long> alertasInformados = new HashSet<>();
		Set<Long> itensInformados = new HashSet<>();

		for (ResolucaoAlertaRequest resolucao : resolucoes) {
			if (!alertasInformados.add(resolucao.getAlertaId())) {
				throw new AlertaResolucaoDuplicadoException();
			}
			if (!itensInformados.add(resolucao.getItemRegistroId())) {
				throw new ItemResolucaoDuplicadoException();
			}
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

	private void validarResolucaoNoCadastro(
			OrigemRegistro origem,
			TipoRegistro tipo,
			List<ItemRegistroRequest> itens) {
		boolean possuiAlertasParaResolver = itens.stream()
				.map(ItemRegistroRequest::getAlertasResolvidosIds)
				.anyMatch(alertasIds -> alertasIds != null && !alertasIds.isEmpty());
		if (!possuiAlertasParaResolver) {
			return;
		}

		if (origem == OrigemRegistro.EMPRESA) {
			throw new ResolucaoAlertaEmpresaNaoPermitidaException();
		}

		if (tipo == TipoRegistro.ABASTECIMENTO) {
			throw new ResolucaoAlertaNaoPermitidaException();
		}
	}

	private void validarIntervalosPermitidos(TipoRegistro tipo, List<ItemRegistroRequest> itens) {
		if (tipo != TipoRegistro.ABASTECIMENTO) {
			return;
		}

		boolean possuiIntervalo = itens.stream()
				.anyMatch(item -> item.getIntervaloKm() != null || item.getIntervaloMeses() != null);
		if (possuiIntervalo) {
			throw new IntervaloAbastecimentoNaoPermitidoException();
		}
	}

	private void validarProdutosAbastecimento(
			TipoRegistro tipo,
			Veiculo veiculo,
			List<ItemRegistroRequest> itens) {
		if (tipo != TipoRegistro.ABASTECIMENTO) {
			return;
		}

		if (veiculo.getTipoCombustivel() == null) {
			throw new TipoCombustivelVeiculoNaoInformadoException();
		}

		for (ItemRegistroRequest item : itens) {
			ProdutoAbastecimento produto = ProdutoAbastecimento
					.localizarPorDescricao(item.getNomeItem())
					.orElseThrow(ProdutoAbastecimentoInvalidoException::new);
			if (!produto.permitidoPara(veiculo.getTipoCombustivel())) {
				throw new ProdutoAbastecimentoInvalidoException();
			}
			item.setNomeItem(produto.getDescricao());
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

	private Veiculo buscarVeiculoParaAtualizacao(Long veiculoId) {
		return veiculoRepository.findByIdParaAtualizacao(veiculoId)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(veiculoId));
	}

	private Veiculo bloquearVeiculoDoRegistro(Long registroId) {
		Long veiculoId = registroVeiculoRepository.findVeiculoIdById(registroId)
				.orElseThrow(() -> new RegistroVeiculoNaoEncontradoException(registroId));
		return buscarVeiculoParaAtualizacao(veiculoId);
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
				registro.getVeiculo().getMarca(),
				registro.getVeiculo().getModelo(),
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

	private record ContextoCadastro(
			Veiculo veiculo,
			AutorizacaoOficina autorizacaoOficina,
			IdentificacaoRegistro identificacao) {
	}

	private record ResolucaoAlerta(Alerta alerta, ItemRegistro itemResolucao) {
	}
}
