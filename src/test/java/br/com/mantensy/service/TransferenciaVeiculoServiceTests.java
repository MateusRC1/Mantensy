package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.mantensy.dto.TransferenciaVeiculoRequest;
import br.com.mantensy.dto.TransferenciaVeiculoResponse;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.TransferenciaVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusTransferencia;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.DestinatarioTransferenciaInativoException;
import br.com.mantensy.exception.SenhaInvalidaException;
import br.com.mantensy.exception.TransferenciaNaoEstaPendenteException;
import br.com.mantensy.exception.TransferenciaParaMesmoUsuarioException;
import br.com.mantensy.exception.TransferenciaPendenteJaExisteException;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.UsuarioNaoEhProprietarioException;
import br.com.mantensy.exception.UsuarioNaoEncontradoException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.TransferenciaVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class TransferenciaVeiculoServiceTests {

	@Mock
	private TransferenciaVeiculoRepository transferenciaVeiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private TransferenciaVeiculoService transferenciaVeiculoService;

	@BeforeEach
	void configurar() {
		transferenciaVeiculoService = new TransferenciaVeiculoService(
				transferenciaVeiculoRepository,
				propriedadeVeiculoRepository,
				veiculoRepository,
				usuarioRepository,
				passwordEncoder,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository));
	}

	@Test
	void deveSolicitarTransferenciaComSenhaValidaEProprietarioAtual() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		request.setEmailDestinatario(" Destinatario@Email.COM ");
		prepararSolicitacaoValida(veiculo, solicitante, destinatario, request);
		when(transferenciaVeiculoRepository.save(any(TransferenciaVeiculo.class)))
				.thenAnswer(invocacao -> {
					TransferenciaVeiculo transferencia = invocacao.getArgument(0);
					transferencia.setId(30L);
					return transferencia;
				});

		TransferenciaVeiculoResponse response = transferenciaVeiculoService.solicitar(request);

		assertEquals(30L, response.getId());
		assertEquals(StatusTransferencia.PENDENTE, response.getStatus());
		assertNull(response.getDataResposta());
		assertEquals("Volkswagen", response.getMarcaVeiculo());
		assertEquals("Polo", response.getModeloVeiculo());
		assertEquals("ABC1D23", response.getPlacaVeiculo());
		assertEquals(destinatario.getId(), response.getDestinatarioId());
		verify(passwordEncoder).matches("senha-confirmacao", solicitante.getSenhaHash());
		verify(usuarioRepository).findByEmail("destinatario@email.com");
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirSolicitacaoComSenhaInvalida() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(solicitante);
		when(passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash()))
				.thenReturn(false);

		assertThrows(SenhaInvalidaException.class, () -> transferenciaVeiculoService.solicitar(request));
		verify(usuarioRepository, never()).findByEmail(any());
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirTransferenciaParaDestinatarioInativo() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", false);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		prepararSolicitacaoValida(veiculo, solicitante, destinatario, request);

		assertThrows(
				DestinatarioTransferenciaInativoException.class,
				() -> transferenciaVeiculoService.solicitar(request));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirTransferenciaParaUsuarioEmpresa() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Empresa", "empresa@email.com", true);
		destinatario.setTipoUsuario(TipoUsuario.EMPRESA);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		prepararSolicitacaoValida(veiculo, solicitante, destinatario, request);

		assertThrows(
				UsuarioNaoEhProprietarioException.class,
				() -> transferenciaVeiculoService.solicitar(request));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirTransferenciaParaSiProprio() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, solicitante);
		prepararSolicitacaoValida(veiculo, solicitante, solicitante, request);

		assertThrows(
				TransferenciaParaMesmoUsuarioException.class,
				() -> transferenciaVeiculoService.solicitar(request));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirTransferenciaParaUsuarioInexistente() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(solicitante);
		when(passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash()))
				.thenReturn(true);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(solicitante, veiculo)));
		when(usuarioRepository.findByEmail(destinatario.getEmail())).thenReturn(Optional.empty());

		assertThrows(
				UsuarioNaoEncontradoException.class,
				() -> transferenciaVeiculoService.solicitar(request));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveValidarPropriedadeAntesDeConsultarDestinatario() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario outroProprietario = criarUsuario(3L, "Outro", "outro@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(solicitante);
		when(passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash()))
				.thenReturn(true);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(outroProprietario, veiculo)));

		assertThrows(AcessoNegadoException.class, () -> transferenciaVeiculoService.solicitar(request));
		verify(usuarioRepository, never()).findByEmail(any());
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirSegundaTransferenciaPendenteParaMesmoVeiculo() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, destinatario);
		prepararSolicitacaoValida(veiculo, solicitante, destinatario, request);
		when(transferenciaVeiculoRepository.existsByVeiculoIdAndStatus(
				veiculo.getId(),
				StatusTransferencia.PENDENTE)).thenReturn(true);

		assertThrows(
				TransferenciaPendenteJaExisteException.class,
				() -> transferenciaVeiculoService.solicitar(request));
		InOrder ordem = org.mockito.Mockito.inOrder(veiculoRepository, transferenciaVeiculoRepository);
		ordem.verify(veiculoRepository).findByIdParaAtualizacao(veiculo.getId());
		ordem.verify(transferenciaVeiculoRepository).existsByVeiculoIdAndStatus(
				veiculo.getId(), StatusTransferencia.PENDENTE);
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveAceitarTransferenciaEPreservarHistoricoDePropriedade() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculo transferencia = criarTransferencia(
				30L,
				veiculo,
				solicitante,
				destinatario,
				StatusTransferencia.PENDENTE);
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(solicitante, veiculo);
		prepararTransferenciaParaAlteracao(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(destinatario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedadeAtual));
		when(transferenciaVeiculoRepository.save(transferencia)).thenReturn(transferencia);

		TransferenciaVeiculoResponse response = transferenciaVeiculoService
				.aceitar(transferencia.getId());

		ArgumentCaptor<PropriedadeVeiculo> propriedadeCaptor =
				ArgumentCaptor.forClass(PropriedadeVeiculo.class);
		verify(propriedadeVeiculoRepository, times(2)).save(propriedadeCaptor.capture());
		List<PropriedadeVeiculo> propriedades = propriedadeCaptor.getAllValues();
		assertSame(propriedadeAtual, propriedades.get(0));
		assertNotNull(propriedadeAtual.getDataFim());
		assertSame(destinatario, propriedades.get(1).getUsuario());
		assertSame(veiculo, propriedades.get(1).getVeiculo());
		assertEquals(propriedadeAtual.getDataFim(), propriedades.get(1).getDataInicio());
		assertNull(propriedades.get(1).getDataFim());
		assertEquals(StatusTransferencia.ACEITA, response.getStatus());
		assertEquals(propriedadeAtual.getDataFim(), response.getDataResposta());
		verify(veiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAlteracaoDeTransferenciaFinalizada() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculo transferencia = criarTransferencia(
				30L,
				veiculo,
				solicitante,
				destinatario,
				StatusTransferencia.RECUSADA);
		prepararTransferenciaParaAlteracao(transferencia);

		assertThrows(
				TransferenciaNaoEstaPendenteException.class,
				() -> transferenciaVeiculoService.aceitar(transferencia.getId()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAceiteQuandoDestinatarioEstiverInativo() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		transferencia.getDestinatario().setAtivo(false);
		prepararTransferenciaParaAlteracao(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(transferencia.getDestinatario());

		assertThrows(
				AcessoNegadoException.class,
				() -> transferenciaVeiculoService.aceitar(transferencia.getId()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAceiteQuandoSolicitanteNaoForMaisProprietarioAtual() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Usuario outroProprietario = criarUsuario(3L, "Outro", "outro@email.com", true);
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(
				outroProprietario,
				transferencia.getVeiculo());
		prepararTransferenciaParaAlteracao(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(transferencia.getDestinatario());
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(
				transferencia.getVeiculo().getId())).thenReturn(Optional.of(propriedadeAtual));

		assertThrows(
				AcessoNegadoException.class,
				() -> transferenciaVeiculoService.aceitar(transferencia.getId()));
		verify(propriedadeVeiculoRepository, never()).save(any());
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRecusarTransferenciaComoDestinatario() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		prepararTransferenciaParaAlteracao(transferencia);
		when(transferenciaVeiculoRepository.save(transferencia)).thenReturn(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(transferencia.getDestinatario());

		TransferenciaVeiculoResponse response = transferenciaVeiculoService.recusar(transferencia.getId());

		assertEquals(StatusTransferencia.RECUSADA, response.getStatus());
		assertNotNull(response.getDataResposta());
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveCancelarTransferenciaComoSolicitante() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		prepararTransferenciaParaAlteracao(transferencia);
		when(transferenciaVeiculoRepository.save(transferencia)).thenReturn(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(transferencia.getSolicitante());

		TransferenciaVeiculoResponse response = transferenciaVeiculoService.cancelar(transferencia.getId());

		assertEquals(StatusTransferencia.CANCELADA, response.getStatus());
		assertNotNull(response.getDataResposta());
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirRecusaPorUsuarioQueNaoEhDestinatario() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Usuario outroUsuario = criarUsuario(99L, "Outro", "outro@email.com", true);
		prepararTransferenciaParaAlteracao(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(outroUsuario);

		assertThrows(
				AcessoNegadoException.class,
				() -> transferenciaVeiculoService.recusar(transferencia.getId()));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAceitePorUsuarioQueNaoEhDestinatario() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Usuario outroUsuario = criarUsuario(99L, "Outro", "outro@email.com", true);
		prepararTransferenciaParaAlteracao(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(outroUsuario);

		assertThrows(
				AcessoNegadoException.class,
				() -> transferenciaVeiculoService.aceitar(transferencia.getId()));
		verify(propriedadeVeiculoRepository, never()).save(any());
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirCancelamentoPorUsuarioQueNaoEhSolicitante() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Usuario outroUsuario = criarUsuario(99L, "Outro", "outro@email.com", true);
		prepararTransferenciaParaAlteracao(transferencia);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(outroUsuario);

		assertThrows(
				AcessoNegadoException.class,
				() -> transferenciaVeiculoService.cancelar(transferencia.getId()));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveListarSomenteTransferenciasPendentesRecebidas() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Long destinatarioId = transferencia.getDestinatario().getId();
		when(usuarioAutenticadoService.getUsuario()).thenReturn(transferencia.getDestinatario());
		when(transferenciaVeiculoRepository
				.findByDestinatarioIdAndStatusOrderByDataSolicitacaoDesc(
						destinatarioId,
						StatusTransferencia.PENDENTE))
				.thenReturn(List.of(transferencia));

		List<TransferenciaVeiculoResponse> response = transferenciaVeiculoService
				.listarPendentesRecebidas();

		assertEquals(1, response.size());
		assertEquals(StatusTransferencia.PENDENTE, response.getFirst().getStatus());
		assertEquals(destinatarioId, response.getFirst().getDestinatarioId());
	}

	@Test
	void deveListarSomenteTransferenciasPendentesEnviadas() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Long solicitanteId = transferencia.getSolicitante().getId();
		when(usuarioAutenticadoService.getUsuario()).thenReturn(transferencia.getSolicitante());
		when(transferenciaVeiculoRepository
				.findBySolicitanteIdAndStatusOrderByDataSolicitacaoDesc(
						solicitanteId,
						StatusTransferencia.PENDENTE))
				.thenReturn(List.of(transferencia));

		List<TransferenciaVeiculoResponse> response = transferenciaVeiculoService
				.listarPendentesEnviadas();

		assertEquals(1, response.size());
		assertEquals(StatusTransferencia.PENDENTE, response.getFirst().getStatus());
		assertEquals(solicitanteId, response.getFirst().getSolicitanteId());
	}

	@Test
	void deveListarTodasAsTransferenciasEnviadasPeloUsuarioAutenticado() {
		TransferenciaVeiculo pendente = criarTransferenciaPendente();
		List<TransferenciaVeiculo> transferencias = List.of(
				pendente,
				criarTransferencia(31L, criarVeiculo(11L), pendente.getSolicitante(),
						pendente.getDestinatario(), StatusTransferencia.ACEITA),
				criarTransferencia(32L, criarVeiculo(12L), pendente.getSolicitante(),
						pendente.getDestinatario(), StatusTransferencia.RECUSADA),
				criarTransferencia(33L, criarVeiculo(13L), pendente.getSolicitante(),
						pendente.getDestinatario(), StatusTransferencia.CANCELADA),
				criarTransferencia(34L, criarVeiculo(14L), pendente.getSolicitante(),
						pendente.getDestinatario(), StatusTransferencia.EXPIRADA));
		Long solicitanteId = pendente.getSolicitante().getId();
		when(usuarioAutenticadoService.getUsuario()).thenReturn(pendente.getSolicitante());
		when(transferenciaVeiculoRepository
				.findBySolicitanteIdOrderByDataSolicitacaoDesc(solicitanteId))
				.thenReturn(transferencias);

		List<TransferenciaVeiculoResponse> response = transferenciaVeiculoService.listarEnviadas();

		assertEquals(
				List.of(
						StatusTransferencia.PENDENTE,
						StatusTransferencia.ACEITA,
						StatusTransferencia.RECUSADA,
						StatusTransferencia.CANCELADA,
						StatusTransferencia.EXPIRADA),
				response.stream().map(TransferenciaVeiculoResponse::getStatus).toList());
		verify(transferenciaVeiculoRepository)
				.findBySolicitanteIdOrderByDataSolicitacaoDesc(solicitanteId);
	}

	private void prepararSolicitacaoValida(
			Veiculo veiculo,
			Usuario solicitante,
			Usuario destinatario,
			TransferenciaVeiculoRequest request) {
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(solicitante);
		when(usuarioRepository.findByEmail(destinatario.getEmail())).thenReturn(Optional.of(destinatario));
		when(passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash()))
				.thenReturn(true);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(solicitante, veiculo)));
	}

	private void prepararTransferenciaParaAlteracao(TransferenciaVeiculo transferencia) {
		when(transferenciaVeiculoRepository.findVeiculoIdById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia.getVeiculo().getId()));
		when(veiculoRepository.findByIdParaAtualizacao(transferencia.getVeiculo().getId()))
				.thenReturn(Optional.of(transferencia.getVeiculo()));
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));
	}

	private TransferenciaVeiculoRequest criarSolicitacao(
			Veiculo veiculo,
			Usuario destinatario) {
		TransferenciaVeiculoRequest request = new TransferenciaVeiculoRequest();
		request.setVeiculoId(veiculo.getId());
		request.setEmailDestinatario(destinatario.getEmail());
		request.setSenhaSolicitante("senha-confirmacao");
		return request;
	}

	private Veiculo criarVeiculo(Long id) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setMarca("Volkswagen");
		veiculo.setModelo("Polo");
		veiculo.setPlaca("ABC1D23");
		return veiculo;
	}

	private Usuario criarUsuario(Long id, String nome, String email, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-" + id);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(ativo);
		return usuario;
	}

	private PropriedadeVeiculo criarPropriedade(Usuario usuario, Veiculo veiculo) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setId(20L);
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		return propriedade;
	}

	private TransferenciaVeiculo criarTransferenciaPendente() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		return criarTransferencia(
				30L,
				veiculo,
				solicitante,
				destinatario,
				StatusTransferencia.PENDENTE);
	}

	private TransferenciaVeiculo criarTransferencia(
			Long id,
			Veiculo veiculo,
			Usuario solicitante,
			Usuario destinatario,
			StatusTransferencia status) {
		TransferenciaVeiculo transferencia = new TransferenciaVeiculo();
		transferencia.setId(id);
		transferencia.setVeiculo(veiculo);
		transferencia.setSolicitante(solicitante);
		transferencia.setDestinatario(destinatario);
		transferencia.setDataSolicitacao(LocalDateTime.now().minusDays(1));
		transferencia.setStatus(status);
		return transferencia;
	}
}
